package com.ascend.workout.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.Button
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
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
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.ascend.workout.AscendApplication
import com.ascend.workout.MainActivity
import com.ascend.workout.domain.util.RoutineSorter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object AscendWidgetIntents {
    const val EXTRA_ACTION = "ascend_widget_action"
    const val ACTION_OPEN_WORKOUT = "open_workout"
    const val ACTION_START_ROUTINE = "start_routine"
    const val EXTRA_ROUTINE_ID = "ascend_widget_routine_id"
}

class AscendWorkoutWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snapshot = withContext(Dispatchers.IO) {
            val container = (context.applicationContext as AscendApplication).container
            if (container.preferences.settings.value.appLockEnabled) {
                return@withContext WidgetState(
                    isLocked = true,
                    isActive = false,
                    title = "Ascend Locked",
                    subtitle = "Unlock app to view workouts",
                    routineId = null
                )
            }
            container.repository.ensureSeeded()
            val active = container.repository.getActiveSessionOnce()
            val nextRoutine = RoutineSorter.sortByDay(container.repository.getRoutinesOnce()).firstOrNull()
            WidgetState(
                isLocked = false,
                isActive = active != null,
                title = active?.session?.name ?: nextRoutine?.routine?.name ?: "Quick Workout",
                subtitle = when {
                    active != null -> {
                        val doneSets = active.sets.count { it.set.isCompleted }
                        "Active session · $doneSets/${active.sets.size} sets logged"
                    }
                    nextRoutine != null -> {
                        "${nextRoutine.routine.splitTag} · ${nextRoutine.exercises.size} exercises"
                    }
                    else -> "Tap to log a training session"
                },
                routineId = if (active == null) nextRoutine?.routine?.id else null
            )
        }

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            setPackage(context.packageName)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            if (snapshot.isActive) {
                putExtra(AscendWidgetIntents.EXTRA_ACTION, AscendWidgetIntents.ACTION_OPEN_WORKOUT)
            } else if (snapshot.routineId != null) {
                putExtra(AscendWidgetIntents.EXTRA_ACTION, AscendWidgetIntents.ACTION_START_ROUTINE)
                putExtra(AscendWidgetIntents.EXTRA_ROUTINE_ID, snapshot.routineId)
            } else {
                putExtra(AscendWidgetIntents.EXTRA_ACTION, AscendWidgetIntents.ACTION_OPEN_WORKOUT)
            }
        }

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            setPackage(context.packageName)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }

        provideContent {
            GlanceTheme {
                WidgetCard(
                    state = snapshot,
                    primaryIntent = launchIntent,
                    openAppIntent = openAppIntent
                )
            }
        }
    }

    companion object {
        suspend fun refresh(context: Context) {
            runCatching {
                AscendWorkoutWidget().updateAll(context.applicationContext)
            }
        }
    }
}

private data class WidgetState(
    val isLocked: Boolean,
    val isActive: Boolean,
    val title: String,
    val subtitle: String,
    val routineId: Long?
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

class AscendWorkoutWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = AscendWorkoutWidget()
}
