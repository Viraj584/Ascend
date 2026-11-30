package com.ascend.workout.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.ascend.workout.data.local.entity.ExerciseEntity
import com.ascend.workout.data.local.entity.RoutineWithExercises
import com.ascend.workout.data.local.entity.WorkoutSessionWithSets
import com.ascend.workout.data.local.entity.WorkoutSetEntity
import com.ascend.workout.data.preferences.AppSettings
import com.ascend.workout.data.preferences.UserPreferences
import com.ascend.workout.data.repository.AscendRepository
import com.ascend.workout.di.AppContainer
import com.ascend.workout.domain.util.RoutineSorter
import com.ascend.workout.domain.util.WorkoutMath
import com.ascend.workout.timer.RestTimerState
import com.ascend.workout.timer.WorkoutTimerManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

data class FinishedWorkoutSummary(
    val name: String,
    val durationSeconds: Long,
    val totalVolumeKg: Double,
    val completedSets: Int,
    val prCount: Int
)

private data class PendingSetUpdate(
    val set: WorkoutSetEntity,
    val weightKg: Double,
    val reps: Int,
    val rpe: Float?,
    val isWarmup: Boolean
)

class WorkoutViewModel(
    private val repository: AscendRepository,
    private val preferences: UserPreferences,
    private val timerManager: WorkoutTimerManager
) : ViewModel() {

    val activeSession: StateFlow<WorkoutSessionWithSets?> = repository.observeActiveSession()
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val routines: StateFlow<List<RoutineWithExercises>> = repository.observeRoutines()
        .map { RoutineSorter.sortByDay(it) }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val exercises: StateFlow<List<ExerciseEntity>> = repository.observeExercises()
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val settings: StateFlow<AppSettings> = preferences.settings
    val restTimer: StateFlow<RestTimerState> = timerManager.state

    private val _previousHints = MutableStateFlow<Map<Long, List<WorkoutSetEntity>>>(emptyMap())
    val previousHints: StateFlow<Map<Long, List<WorkoutSetEntity>>> = _previousHints.asStateFlow()

    private val _lastSummary = MutableStateFlow<FinishedWorkoutSummary?>(null)
    val lastSummary: StateFlow<FinishedWorkoutSummary?> = _lastSummary.asStateFlow()

    private val pendingUpdates = ConcurrentHashMap<Long, PendingSetUpdate>()
    private val debounceJobs = ConcurrentHashMap<Long, Job>()
    private var cachedHintsSessionId: Long? = null

    init {
        viewModelScope.launch {
            activeSession
                .map { session ->
                    session?.let { s -> s.session.id to s.sets.map { it.exercise.id }.distinct() }
                }
                .distinctUntilChanged()
                .collectLatest { sessionExercises ->
                    if (sessionExercises == null) {
                        cachedHintsSessionId = null
                        _previousHints.value = emptyMap()
                        return@collectLatest
                    }
                    val (sessionId, exerciseIds) = sessionExercises
                    val baseMap = if (cachedHintsSessionId == sessionId) {
                        _previousHints.value.toMutableMap()
                    } else {
                        cachedHintsSessionId = sessionId
                        mutableMapOf()
                    }
                    val missingIds = exerciseIds.filter { it !in baseMap }
                    if (missingIds.isNotEmpty()) {
                        withContext(Dispatchers.IO) {
                            missingIds.forEach { exId ->
                                baseMap[exId] = repository.getLastSessionSetsForExercise(
                                    exerciseId = exId,
                                    excludeSessionId = sessionId
                                )
                            }
                        }
                        _previousHints.value = baseMap
                    }
                }
        }
    }

    fun startEmptyWorkout(name: String = "Quick Workout") {
        viewModelScope.launch {
            repository.startEmptyWorkout(name)
        }
    }

    fun startFromRoutine(routineId: Long) {
        viewModelScope.launch {
            repository.startWorkoutFromRoutine(routineId)
        }
    }

    fun addExercise(exerciseId: Long) {
        val sessionId = activeSession.value?.session?.id ?: return
        viewModelScope.launch {
            repository.addExerciseToActiveSession(sessionId, exerciseId)
        }
    }

    fun addSet(exerciseId: Long, exerciseOrder: Int) {
        val sessionId = activeSession.value?.session?.id ?: return
        viewModelScope.launch {
            flushAllPendingSetUpdates()
            repository.addSetToExerciseInSession(sessionId, exerciseId, exerciseOrder)
        }
    }

    fun updateSet(
        set: WorkoutSetEntity,
        displayWeight: Double,
        reps: Int,
        rpe: Float?,
        isWarmup: Boolean
    ) {
        val canonicalKg = WorkoutMath.toCanonicalKg(displayWeight, settings.value.weightUnit)
        val pending = PendingSetUpdate(set, canonicalKg, reps, rpe, isWarmup)
        pendingUpdates[set.id] = pending
        debounceJobs[set.id]?.cancel()
        debounceJobs[set.id] = viewModelScope.launch {
            delay(180L)
            pendingUpdates.remove(set.id)?.let { item ->
                repository.updateSetValues(item.set, item.weightKg, item.reps, item.rpe, item.isWarmup)
            }
            debounceJobs.remove(set.id)
        }
    }

    fun toggleSetCompleted(set: WorkoutSetEntity, exercise: ExerciseEntity) {
        viewModelScope.launch {
            debounceJobs.remove(set.id)?.cancel()
            val targetSet = pendingUpdates.remove(set.id)?.let { item ->
                val updated = item.set.copy(
                    weightKg = item.weightKg.coerceAtLeast(0.0),
                    reps = item.reps.coerceAtLeast(0),
                    rpe = item.rpe?.coerceIn(5.0f, 10.0f),
                    isWarmup = item.isWarmup
                )
                repository.updateSetValues(item.set, item.weightKg, item.reps, item.rpe, item.isWarmup)
                updated
            } ?: set

            val completedNow = repository.toggleSetCompleted(targetSet)
            if (completedNow) {
                val restSec = exercise.defaultRestSeconds.takeIf { it > 0 }
                    ?: settings.value.defaultRestSeconds
                timerManager.start(restSec, exercise.name)
            }
        }
    }

    fun deleteSet(setId: Long) {
        debounceJobs.remove(setId)?.cancel()
        pendingUpdates.remove(setId)
        viewModelScope.launch {
            repository.deleteSet(setId)
        }
    }

    fun removeExerciseFromSession(exerciseId: Long, exerciseOrder: Int) {
        val sessionId = activeSession.value?.session?.id ?: return
        viewModelScope.launch {
            flushAllPendingSetUpdates()
            repository.removeExerciseFromSession(sessionId, exerciseId, exerciseOrder)
        }
    }

    fun updateSessionName(name: String) {
        val session = activeSession.value?.session ?: return
        viewModelScope.launch {
            repository.updateActiveSessionMeta(session, name, session.notes)
        }
    }

    fun finishWorkout(notes: String) {
        val current = activeSession.value ?: return
        viewModelScope.launch {
            flushAllPendingSetUpdates()
            timerManager.skip()
            val finished = repository.finishActiveWorkout(current.session.id, notes) ?: return@launch
            val latestSession = activeSession.value ?: current
            val completedWorking = latestSession.sets.filter { it.set.isCompleted }
            val durationSec = ((finished.finishedAt ?: System.currentTimeMillis()) - finished.startedAt) / 1000L
            _lastSummary.value = FinishedWorkoutSummary(
                name = finished.name,
                durationSeconds = durationSec.coerceAtLeast(0L),
                totalVolumeKg = finished.totalVolumeKg,
                completedSets = completedWorking.size,
                prCount = completedWorking.count { it.set.isPr }
            )
        }
    }

    fun discardWorkout() {
        val sessionId = activeSession.value?.session?.id ?: return
        debounceJobs.values.forEach { it.cancel() }
        debounceJobs.clear()
        pendingUpdates.clear()
        viewModelScope.launch {
            timerManager.skip()
            repository.discardActiveWorkout(sessionId)
        }
    }

    private suspend fun flushAllPendingSetUpdates() {
        val keys = pendingUpdates.keys.toList()
        keys.forEach { key ->
            debounceJobs.remove(key)?.cancel()
            pendingUpdates.remove(key)?.let { item ->
                repository.updateSetValues(item.set, item.weightKg, item.reps, item.rpe, item.isWarmup)
            }
        }
    }

    fun dismissSummary() {
        _lastSummary.value = null
    }

    fun startRestTimer(seconds: Int, label: String = "") = timerManager.start(seconds, label)
    fun pauseOrResumeRestTimer() = timerManager.pauseOrResume()
    fun adjustRestTimer(deltaSeconds: Int) = timerManager.adjustSeconds(deltaSeconds)
    fun skipRestTimer() = timerManager.skip()

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return WorkoutViewModel(
                        repository = container.repository,
                        preferences = container.preferences,
                        timerManager = container.timerManager
                    ) as T
                }
            }
    }
}
