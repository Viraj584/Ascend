package com.ascend.workout.widget

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.service.quicksettings.TileService
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.Button
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.action.ActionParameters
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.ascend.workout.AscendApplication
import com.ascend.workout.MainActivity
import com.ascend.workout.data.local.entity.RoutineWithExercises
import com.ascend.workout.data.local.entity.WorkoutSessionWithSets
import com.ascend.workout.domain.model.ExerciseTrackingType
import com.ascend.workout.domain.model.WeightUnit
import com.ascend.workout.domain.util.RoutineSorter
import com.ascend.workout.domain.util.WorkoutMath
import com.ascend.workout.tile.AscendQuickTileService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

object AscendWidgetIntents {
    const val SHORTCUT_ACTIVITY = "com.ascend.workout.WorkoutShortcut"
    const val EXTRA_ACTION = "ascend_widget_action"
    const val ACTION_OPEN_WORKOUT = "open_workout"
    const val ACTION_START_ROUTINE = "start_routine"
    const val EXTRA_ROUTINE_ID = "ascend_widget_routine_id"
}

class CompleteNextSetAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val container = (context.applicationContext as AscendApplication).container
        if (container.preferences.settings.value.appLockEnabled) {
            AscendWorkoutWidget.refresh(context)
            return
        }

        val completedInfo = withContext(Dispatchers.IO) {
            val active = container.repository.getActiveSessionOnce() ?: return@withContext null
            val nextItem = active.sets
                .sortedWith(compareBy({ it.set.exerciseOrder }, { it.set.setNumber }))
                .firstOrNull { !it.set.isCompleted }
                ?: return@withContext null
            if (container.preferences.settings.value.appLockEnabled) return@withContext null
            val completedNow = container.repository.toggleSetCompleted(nextItem.set)
            if (completedNow) {
                val restSec = nextItem.exercise.defaultRestSeconds.takeIf { it > 0 }
                    ?: container.preferences.settings.value.defaultRestSeconds
                restSec to nextItem.exercise.name
            } else {
                null
            }
        }

        if (completedInfo != null) {
            withContext(Dispatchers.Main.immediate) {
                container.timerManager.start(completedInfo.first, completedInfo.second)
            }
        }

        AscendWorkoutWidget.refresh(context)
        runCatching {
            TileService.requestListeningState(
                context.applicationContext,
                ComponentName(context.applicationContext, AscendQuickTileService::class.java)
            )
        }
    }
}

class AscendWorkoutWidget : GlanceAppWidget() {

    @OptIn(ExperimentalCoroutinesApi::class)
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val container = (context.applicationContext as AscendApplication).container
        val snapshots = container.preferences.settings
            .map { it.appLockEnabled to it.weightUnit }
            .distinctUntilChanged()
            .flatMapLatest { (locked, unit) ->
                if (locked) {
                    flowOf(LockedWidgetState)
                } else {
                    val repository = container.repository
                    repository.ensureSeeded()
                    combine(repository.observeActiveSession(), repository.observeRoutines()) { active, routines ->
                        workoutState(active, routines, unit)
                    }
                }
            }
            .flowOn(Dispatchers.IO)
        val initial = snapshots.first()
        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }

        provideContent {
            val state = snapshots.collectAsState(initial).value
            val routineId = state.routineId
            val shortcut = Intent().setClassName(context, AscendWidgetIntents.SHORTCUT_ACTIVITY).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                if (routineId != null) {
                    putExtra(AscendWidgetIntents.EXTRA_ACTION, AscendWidgetIntents.ACTION_START_ROUTINE)
                    putExtra(AscendWidgetIntents.EXTRA_ROUTINE_ID, routineId)
                } else {
                    putExtra(AscendWidgetIntents.EXTRA_ACTION, AscendWidgetIntents.ACTION_OPEN_WORKOUT)
                }
            }
            GlanceTheme {
                WidgetCard(
                    state = state,
                    primaryIntent = if (state.isLocked) openAppIntent else shortcut,
                    openAppIntent = openAppIntent
                )
            }
        }
    }

    private fun workoutState(
        active: WorkoutSessionWithSets?,
        routines: List<RoutineWithExercises>,
        unit: WeightUnit
    ): WidgetState {
        val nextRoutine = if (active == null) RoutineSorter.sortByDay(routines).firstOrNull() else null
        val nextSet = active?.sets
            ?.sortedWith(compareBy({ it.set.exerciseOrder }, { it.set.setNumber }))
            ?.firstOrNull { !it.set.isCompleted }

        val subtitleText = when {
            active != null -> {
                val doneSets = active.sets.count { it.set.isCompleted }
                if (nextSet != null) {
                    val targetDesc = formatNextSetTarget(nextSet.exercise.trackingType, nextSet.set.weightKg, nextSet.set.reps, nextSet.set.durationSeconds, unit)
                    "$doneSets/${active.sets.size} · Next: ${nextSet.exercise.name} ($targetDesc)"
                } else {
                    "All ${active.sets.size} sets logged — ready to finish"
                }
            }
            nextRoutine != null -> {
                "${nextRoutine.routine.splitTag} · ${nextRoutine.exercises.size} exercises"
            }
            else -> "Tap to log a training session"
        }

        return WidgetState(
            isLocked = false,
            isActive = active != null,
            title = active?.session?.name ?: nextRoutine?.routine?.name ?: "Quick Workout",
            subtitle = subtitleText,
            routineId = if (active == null) nextRoutine?.routine?.id else null,
            hasPendingSet = active != null && nextSet != null
        )
    }

    private fun formatNextSetTarget(
        trackingType: ExerciseTrackingType,
        weightKg: Double,
        reps: Int,
        durationSeconds: Int?,
        unit: WeightUnit
    ): String = when (trackingType) {
        ExerciseTrackingType.TIMED -> "${durationSeconds ?: 45}s"
        ExerciseTrackingType.CARDIO -> "${((durationSeconds ?: 900) / 60).coerceAtLeast(1)}m"
        ExerciseTrackingType.WEIGHT_REPS -> "${WorkoutMath.formatWeight(weightKg, unit)} × $reps"
    }

    companion object {
        suspend fun refresh(context: Context) {
            runCatching {
                AscendWorkoutWidget().updateAll(context.applicationContext)
            }
        }
    }
}

private val LockedWidgetState = WidgetState(
    isLocked = true,
    isActive = false,
    title = "Ascend Locked",
    subtitle = "Unlock app to view workouts",
    routineId = null,
    hasPendingSet = false
)

private data class WidgetState(
    val isLocked: Boolean,
    val isActive: Boolean,
    val title: String,
    val subtitle: String,
    val routineId: Long?,
    val hasPendingSet: Boolean
)

@Composable
private fun WidgetCard(
    state: WidgetState,
    primaryIntent: Intent,
    openAppIntent: Intent
) {
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(16.dp)
            .background(GlanceTheme.colors.widgetBackground)
            .clickable(actionStartActivity(openAppIntent))
            .padding(14.dp),
        verticalAlignment = Alignment.Vertical.CenterVertically
    ) {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.Vertical.CenterVertically
        ) {
            Text(
                text = when {
                    state.isLocked -> "APP LOCKED"
                    state.isActive -> "LIVE WORKOUT"
                    else -> "NEXT WORKOUT"
                },
                style = TextStyle(
                    color = GlanceTheme.colors.primary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            )
        }
        Spacer(GlanceModifier.height(4.dp))
        Text(
            text = state.title,
            maxLines = 1,
            style = TextStyle(
                color = GlanceTheme.colors.onSurface,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
        )
        Spacer(GlanceModifier.height(2.dp))
        Text(
            text = state.subtitle,
            maxLines = 1,
            style = TextStyle(
                color = GlanceTheme.colors.onSurfaceVariant,
                fontSize = 12.sp
            )
        )
        Spacer(GlanceModifier.height(10.dp))
        if (!state.isLocked && state.isActive && state.hasPendingSet) {
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.Vertical.CenterVertically
            ) {
                Button(
                    text = "Log Set ✓",
                    onClick = actionRunCallback<CompleteNextSetAction>(),
                    modifier = GlanceModifier.defaultWeight()
                )
                Spacer(GlanceModifier.width(8.dp))
                Button(
                    text = "Open",
                    onClick = actionStartActivity(primaryIntent),
                    modifier = GlanceModifier.defaultWeight()
                )
            }
        } else {
            Button(
                text = when {
                    state.isLocked -> "Unlock & Open"
                    state.isActive -> "Resume"
                    else -> "Start Workout"
                },
                onClick = actionStartActivity(primaryIntent),
                modifier = GlanceModifier.fillMaxWidth()
            )
        }
    }
}

class AscendWorkoutWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = AscendWorkoutWidget()
}
