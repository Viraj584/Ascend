package com.ascend.workout.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.ascend.workout.BuildConfig
import com.ascend.workout.data.local.entity.BodyMetricEntity
import com.ascend.workout.data.local.entity.ExerciseEntity
import com.ascend.workout.data.local.entity.WorkoutSessionWithSets
import com.ascend.workout.data.preferences.AppSettings
import com.ascend.workout.data.preferences.PhysiqueProfile
import com.ascend.workout.data.preferences.UserPreferences
import com.ascend.workout.data.repository.AscendRepository
import com.ascend.workout.data.security.AppLockManager
import com.ascend.workout.di.AppContainer
import com.ascend.workout.domain.export.DataExportCodec
import com.ascend.workout.health.HealthConnectStatus
import com.ascend.workout.health.HealthConnectSyncManager
import com.ascend.workout.health.HealthSyncSummary
import com.ascend.workout.domain.model.AppThemeMode
import com.ascend.workout.domain.model.Equipment
import com.ascend.workout.domain.model.MuscleGroup
import com.ascend.workout.domain.model.WeightUnit
import com.ascend.workout.domain.util.WorkoutMath
import com.ascend.workout.ui.components.ChartPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.DayOfWeek
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import java.util.Locale

data class ExerciseStatsUi(
    val bestWeightKg: Double = 0.0,
    val bestEstimated1RmKg: Double = 0.0,
    val totalCompletedSets: Int = 0,
    val trendPoints: List<ChartPoint> = emptyList()
)

data class BodyStatsSummaryUi(
    val startingWeightKg: Double? = null,
    val currentWeightKg: Double? = null,
    val weightDeltaKg: Double? = null,
    val heightCm: Double? = null,
    val bmi: Double? = null,
    val bmiCategory: String? = null,
    val estimatedBmrKcal: Int? = null
)

data class ProgressOverviewUi(
    val totalWorkouts: Int = 0,
    val totalVolumeKg: Double = 0.0,
    val totalPrs: Int = 0,
    val weeklyVolumePoints: List<ChartPoint> = emptyList()
)

@OptIn(ExperimentalCoroutinesApi::class)
class ProgressAndLibraryViewModel(
    private val repository: AscendRepository,
    private val preferences: UserPreferences,
    private val appLockManager: AppLockManager,
    private val healthSyncManager: HealthConnectSyncManager
) : ViewModel() {

    private val _healthStatus = MutableStateFlow(healthSyncManager.getAvailability())
    val healthStatus: StateFlow<HealthConnectStatus> = _healthStatus.asStateFlow()

    private val _healthPermissionsGranted = MutableStateFlow(false)
    val healthPermissionsGranted: StateFlow<Boolean> = _healthPermissionsGranted.asStateFlow()

    private val _healthSyncFeedback = MutableStateFlow<String?>(null)
    val healthSyncFeedback: StateFlow<String?> = _healthSyncFeedback.asStateFlow()

    private val _isHealthSyncing = MutableStateFlow(false)
    val isHealthSyncing: StateFlow<Boolean> = _isHealthSyncing.asStateFlow()

    val requiredHealthPermissions: Set<String> = healthSyncManager.permissions

    val settings: StateFlow<AppSettings> = preferences.settings
    val profile: StateFlow<PhysiqueProfile> = preferences.profile
    val hasCompletedOnboarding: StateFlow<Boolean> = preferences.hasCompletedOnboarding

    val allExercises: StateFlow<List<ExerciseEntity>> = repository.observeExercises()
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val completedSessions: StateFlow<List<WorkoutSessionWithSets>> =
        repository.observeCompletedSessions()
            .distinctUntilChanged()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val bodyMetrics: StateFlow<List<BodyMetricEntity>> = repository.observeBodyMetrics()
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val bodyStatsSummary: StateFlow<BodyStatsSummaryUi> = combine(
        bodyMetrics,
        profile
    ) { metrics, prof ->
        val weightEntries = metrics
            .filter { it.weightKg != null }
            .sortedBy { it.recordedAt }
        val starting = weightEntries.firstOrNull()?.weightKg ?: prof.weightKg
        val current = weightEntries.lastOrNull()?.weightKg ?: prof.weightKg
        val delta = if (starting != null && current != null && weightEntries.size >= 2) {
            current - starting
        } else null
        val bmi = WorkoutMath.calculateBmi(current, prof.heightCm)
        val bmr = WorkoutMath.estimatedBmrKcal(
            weightKg = current,
            heightCm = prof.heightCm,
            age = prof.age,
            sex = prof.biologicalSex
        )
        BodyStatsSummaryUi(
            startingWeightKg = starting,
            currentWeightKg = current,
            weightDeltaKg = delta,
            heightCm = prof.heightCm,
            bmi = bmi,
            bmiCategory = bmi?.let { WorkoutMath.bmiCategory(it) },
            estimatedBmrKcal = bmr
        )
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), BodyStatsSummaryUi())

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _muscleFilter = MutableStateFlow<MuscleGroup?>(null)
    val muscleFilter: StateFlow<MuscleGroup?> = _muscleFilter.asStateFlow()

    private val _equipmentFilter = MutableStateFlow<Equipment?>(null)
    val equipmentFilter: StateFlow<Equipment?> = _equipmentFilter.asStateFlow()

    val filteredExercises: StateFlow<List<ExerciseEntity>> = combine(
        allExercises,
        _searchQuery,
        _muscleFilter,
        _equipmentFilter
    ) { list, query, muscle, equip ->
        val q = query.trim().lowercase()
        if (q.isEmpty() && muscle == null && equip == null) {
            list
        } else {
            list.filter { ex ->
                (q.isEmpty() || ex.name.lowercase().contains(q) || ex.muscleGroup.displayName.lowercase().contains(q)) &&
                    (muscle == null || ex.muscleGroup == muscle) &&
                    (equip == null || ex.equipment == equip)
            }
        }
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _selectedExerciseId = MutableStateFlow<Long?>(null)
    val selectedExerciseId: StateFlow<Long?> = _selectedExerciseId.asStateFlow()

    val selectedExerciseStats: StateFlow<ExerciseStatsUi> = combine(
        _selectedExerciseId,
        settings.map { it.weightUnit }.distinctUntilChanged()
    ) { exId, unit ->
        exId to unit
    }.flatMapLatest { (exId, unit) ->
        if (exId == null) {
            flowOf(ExerciseStatsUi())
        } else {
            repository.observeCompletedSetsForExercise(exId).map { sets ->
                val working = sets.filter { !it.isWarmup && it.weightKg > 0.0 && it.reps > 0 }
                val bestWeight = working.maxOfOrNull { it.weightKg } ?: 0.0
                val best1Rm = working.maxOfOrNull {
                    WorkoutMath.estimatedOneRepMaxKg(it.weightKg, it.reps)
                } ?: 0.0

                val zone = ZoneId.systemDefault()
                val perSessionBest = working
                    .groupBy { it.sessionId }
                    .values
                    .mapNotNull { sessionSets ->
                        val top1Rm = sessionSets.maxOfOrNull {
                            WorkoutMath.estimatedOneRepMaxKg(it.weightKg, it.reps)
                        } ?: return@mapNotNull null
                        val ts = sessionSets.firstOrNull()?.completedAt ?: System.currentTimeMillis()
                        val dateLabel = Instant.ofEpochMilli(ts).atZone(zone).toLocalDate()
                            .format(SHORT_DATE_FMT)
                        ChartPoint(
                            label = dateLabel,
                            value = WorkoutMath.toDisplayWeight(top1Rm, unit)
                        )
                    }
                    .takeLast(12)

                ExerciseStatsUi(
                    bestWeightKg = bestWeight,
                    bestEstimated1RmKg = best1Rm,
                    totalCompletedSets = working.size,
                    trendPoints = perSessionBest
                )
            }
        }
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ExerciseStatsUi())

    val progressOverview: StateFlow<ProgressOverviewUi> = combine(
        completedSessions,
        settings.map { it.weightUnit }.distinctUntilChanged()
    ) { sessions, unit ->
        val totalVol = sessions.sumOf { it.session.totalVolumeKg }
        val totalPrs = sessions.sumOf { s -> s.sets.count { it.set.isPr } }

        val zone = ZoneId.systemDefault()
        val byWeek = sessions
            .sortedBy { it.session.startedAt }
            .groupBy { s ->
                Instant.ofEpochMilli(s.session.startedAt)
                    .atZone(zone)
                    .toLocalDate()
                    .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            }
            .entries
            .sortedBy { it.key }
            .takeLast(8)
            .map { (weekStartDate, weekSessions) ->
                val sumKg = weekSessions.sumOf { it.session.totalVolumeKg }
                ChartPoint(
                    label = weekStartDate.format(WEEK_DATE_FMT),
                    value = WorkoutMath.toDisplayWeight(sumKg, unit)
                )
            }

        ProgressOverviewUi(
            totalWorkouts = sessions.size,
            totalVolumeKg = totalVol,
            totalPrs = totalPrs,
            weeklyVolumePoints = byWeek
        )
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ProgressOverviewUi())

    fun savePhysiqueProfile(
        newProfile: PhysiqueProfile,
        seedWeightBaseline: Boolean = true
    ) {
        preferences.saveProfile(newProfile, markOnboardingComplete = true)
        val weight = newProfile.weightKg
        if (seedWeightBaseline && weight != null && weight > 0.0) {
            viewModelScope.launch {
                repository.seedBaselineBodyWeightIfEmpty(weight)
            }
        }
    }

    fun skipOnboarding() {
        preferences.skipOnboarding()
    }

    fun setSearchQuery(q: String) {
        _searchQuery.value = q
    }

    fun setMuscleFilter(muscle: MuscleGroup?) {
        _muscleFilter.value = if (_muscleFilter.value == muscle) null else muscle
    }

    fun setEquipmentFilter(equipment: Equipment?) {
        _equipmentFilter.value = if (_equipmentFilter.value == equipment) null else equipment
    }

    fun selectExerciseForStats(exerciseId: Long?) {
        _selectedExerciseId.value = exerciseId
    }

    fun createCustomExercise(
        name: String,
        muscleGroup: MuscleGroup,
        equipment: Equipment,
        instructions: String,
        defaultRestSeconds: Int
    ) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.createCustomExercise(
                name = name,
                muscleGroup = muscleGroup,
                equipment = equipment,
                instructions = instructions,
                defaultRestSeconds = defaultRestSeconds
            )
        }
    }

    fun deleteCustomExercise(exercise: ExerciseEntity) {
        viewModelScope.launch {
            repository.deleteExercise(exercise)
        }
    }

    fun deleteCompletedSession(sessionId: Long) {
        viewModelScope.launch {
            repository.deleteCompletedSession(sessionId)
        }
    }

    fun logBodyMetric(
        weightDisplay: Double?,
        bodyFatPercent: Float?,
        waistDisplay: Double?,
        chestDisplay: Double?,
        armDisplay: Double?,
        thighDisplay: Double?,
        notes: String
    ) {
        val unit = settings.value.weightUnit
        val weightKg = weightDisplay?.let { WorkoutMath.toCanonicalKg(it, unit) }
        val now = System.currentTimeMillis()
        viewModelScope.launch {
            val insertedId = repository.logBodyMetric(
                weightKg = weightKg,
                bodyFatPercent = bodyFatPercent,
                waistCm = waistDisplay?.let { WorkoutMath.toCanonicalCm(it, unit) },
                chestCm = chestDisplay?.let { WorkoutMath.toCanonicalCm(it, unit) },
                armCm = armDisplay?.let { WorkoutMath.toCanonicalCm(it, unit) },
                thighCm = thighDisplay?.let { WorkoutMath.toCanonicalCm(it, unit) },
                notes = notes,
                recordedAtMillis = now
            )
            if (weightKg != null && weightKg > 0.0) {
                healthSyncManager.syncBodyWeightIfAutoEnabled(insertedId, weightKg, now)
            }
        }
    }

    fun deleteBodyMetric(id: Long) {
        viewModelScope.launch {
            repository.deleteBodyMetric(id)
        }
    }

    fun setWeightUnit(unit: WeightUnit) = preferences.setWeightUnit(unit)
    fun setDefaultRestSeconds(seconds: Int) = preferences.setDefaultRestSeconds(seconds)
    fun setTimerSoundEnabled(enabled: Boolean) = preferences.setTimerSoundEnabled(enabled)
    fun setTimerVibrationEnabled(enabled: Boolean) = preferences.setTimerVibrationEnabled(enabled)
    fun setDynamicColorEnabled(enabled: Boolean) = preferences.setDynamicColorEnabled(enabled)
    fun setThemeMode(mode: AppThemeMode) = preferences.setThemeMode(mode)
    fun setHealthConnectAutoSync(enabled: Boolean) = preferences.setHealthConnectAutoSync(enabled)

    fun refreshHealthConnectState() {
        _healthStatus.value = healthSyncManager.getAvailability()
        viewModelScope.launch {
            _healthPermissionsGranted.value = healthSyncManager.hasAllPermissions()
        }
    }

    fun syncHealthConnectNow() {
        if (_isHealthSyncing.value) return
        viewModelScope.launch {
            _isHealthSyncing.value = true
            _healthStatus.value = healthSyncManager.getAvailability()
            val summary: HealthSyncSummary = runCatching {
                healthSyncManager.syncAllNow()
            }.getOrElse { err ->
                HealthSyncSummary(message = "Health Connect sync error: ${err.localizedMessage ?: "unknown error"}")
            }
            _healthPermissionsGranted.value = healthSyncManager.hasAllPermissions()
            _healthSyncFeedback.value = summary.message
            _isHealthSyncing.value = false
        }
    }

    fun enableAppLock(pin: String, enableBiometric: Boolean) {
        preferences.enableAppLockWithPin(pin, enableBiometric)
    }

    fun setBiometricLockEnabled(enabled: Boolean) {
        preferences.setBiometricLockEnabled(enabled)
    }

    fun verifyBackupPin(pin: String): Boolean = preferences.verifyBackupPin(pin)

    fun updateBackupPin(currentPin: String, newPin: String): Boolean {
        if (!preferences.verifyBackupPin(currentPin)) return false
        preferences.updateBackupPin(newPin)
        return true
    }

    fun disableAppLockWithPin(currentPin: String): Boolean {
        if (!preferences.verifyBackupPin(currentPin)) return false
        preferences.disableAppLock()
        appLockManager.unlock()
        return true
    }

    fun disableAppLockAfterBiometric() {
        preferences.disableAppLock()
        appLockManager.unlock()
    }

    fun getAppLockManager(): AppLockManager = appLockManager

    suspend fun exportBackupJson(): String = withContext(Dispatchers.Default) {
        val exercises = repository.getAllExercisesOnce()
        val routines = repository.observeRoutines().first()
        val sessions = completedSessions.value
        val metrics = bodyMetrics.value
        DataExportCodec.encodeSnapshot(
            appVersion = BuildConfig.VERSION_NAME,
            exercises = exercises,
            routines = routines,
            sessions = sessions,
            bodyMetrics = metrics
        )
    }

    companion object {
        private val SHORT_DATE_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("MM/dd", Locale.US)
        private val WEEK_DATE_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM d", Locale.US)

        fun factory(container: AppContainer): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return ProgressAndLibraryViewModel(
                        repository = container.repository,
                        preferences = container.preferences,
                        appLockManager = container.appLockManager,
                        healthSyncManager = container.healthSyncManager
                    ) as T
                }
            }
    }
}
