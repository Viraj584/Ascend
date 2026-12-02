package com.ascend.workout.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ascend.workout.R
import com.ascend.workout.data.local.entity.BodyMetricEntity
import com.ascend.workout.data.local.entity.WorkoutSessionWithSets
import com.ascend.workout.domain.analytics.ConsistencySummary
import com.ascend.workout.domain.analytics.MesocycleStatus
import com.ascend.workout.domain.analytics.MuscleRecoveryStatus
import com.ascend.workout.domain.analytics.RecoveryLevel
import com.ascend.workout.domain.model.ExerciseTrackingType
import com.ascend.workout.domain.model.WeightUnit
import com.ascend.workout.domain.util.WorkoutMath
import com.ascend.workout.ui.components.AscendCard
import com.ascend.workout.ui.components.ChartPoint
import com.ascend.workout.ui.components.HydrationTrackerCard
import com.ascend.workout.ui.components.PillBadge
import com.ascend.workout.ui.components.StatTile
import com.ascend.workout.ui.components.TrendLineChart
import com.ascend.workout.ui.viewmodel.BodyStatsSummaryUi
import com.ascend.workout.ui.viewmodel.ProgressAndLibraryViewModel
import com.ascend.workout.ui.viewmodel.ProgressOverviewUi
import com.ascend.workout.ui.viewmodel.SessionHistoryItemUi
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProgressScreen(
    viewModel: ProgressAndLibraryViewModel,
    onOpenSettings: () -> Unit,
    onEditPhysiqueProfile: () -> Unit,
    onOpenWaterCalculator: () -> Unit = {}
) {
    val bodyStats by viewModel.bodyStatsSummary.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableIntStateOf(0) }
    var inspectedSession by remember { mutableStateOf<WorkoutSessionWithSets?>(null) }
    var showLogBodyDialog by remember { mutableStateOf(false) }

    if (showLogBodyDialog) {
        LogBodyMetricDialog(
            unit = settings.weightUnit,
            onDismiss = { showLogBodyDialog = false },
            onSave = { weight, bf, waist, chest, arm, thigh, notes ->
                viewModel.logBodyMetric(weight, bf, waist, chest, arm, thigh, notes)
                showLogBodyDialog = false
            }
        )
    }

    inspectedSession?.let { sw ->
        ModalBottomSheet(
            onDismissRequest = { inspectedSession = null },
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ) {
            SessionDetailSheet(
                sessionWithSets = sw,
                unit = settings.weightUnit,
                onDelete = {
                    viewModel.deleteCompletedSession(sw.session.id)
                    inspectedSession = null
                }
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Progress",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            IconButton(onClick = onOpenSettings) {
                Icon(
                    Icons.Rounded.Settings,
                    contentDescription = "Settings",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        SecondaryTabRow(
            selectedTabIndex = selectedTab,
            containerColor = MaterialTheme.colorScheme.background,
            contentColor = MaterialTheme.colorScheme.primary
        ) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("Analytics & History") }
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("Body Log") }
            )
        }

        if (selectedTab == 0) {
            val overview by viewModel.progressOverview.collectAsStateWithLifecycle()
            val sessionSummaries by viewModel.completedSessionSummaries.collectAsStateWithLifecycle()
            AnalyticsAndHistoryTab(
                bodyStats = bodyStats,
                overview = overview,
                sessionSummaries = sessionSummaries,
                unit = settings.weightUnit,
                onToggleDeload = viewModel::setDeloadModeEnabled,
                onResetMesocycle = viewModel::resetMesocycleBlock,
                onInspectSession = { inspectedSession = it },
                onEditPhysiqueProfile = onEditPhysiqueProfile
            )
        } else {
            val bodyMetrics by viewModel.bodyMetrics.collectAsStateWithLifecycle()
            val todayWaterMl by viewModel.todayWaterTotalMl.collectAsStateWithLifecycle()
            BodyMetricsTab(
                bodyStats = bodyStats,
                metrics = bodyMetrics,
                unit = settings.weightUnit,
                todayWaterTotalMl = todayWaterMl,
                dailyWaterGoalMl = settings.waterDailyGoalMl,
                waterReminderEnabled = settings.waterReminderEnabled,
                nextWaterReminderLabel = remember(
                    settings.waterReminderEnabled,
                    settings.waterReminderIntervalMinutes,
                    settings.waterReminderStartHour,
                    settings.waterReminderEndHour
                ) { viewModel.getNextWaterReminderLabel() },
                onQuickLogWater = viewModel::logWater,
                onOpenWaterCalculator = onOpenWaterCalculator,
                onOpenLogDialog = { showLogBodyDialog = true },
                onEditPhysiqueProfile = onEditPhysiqueProfile,
                onDeleteMetric = viewModel::deleteBodyMetric
            )
        }
    }
}

@Composable
private fun BodyStatsSummaryCard(
    stats: BodyStatsSummaryUi,
    unit: WeightUnit,
    onEditProfile: () -> Unit
) {
    AscendCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Physique Summary",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            TextButton(onClick = onEditProfile) {
                Text(if (stats.currentWeightKg == null && stats.heightCm == null) "Set Up" else "Edit Profile")
            }
        }

        if (stats.currentWeightKg == null && stats.heightCm == null) {
            Text(
                text = "Add your weight, height, and age in Physique Profile to track weight delta, BMI, and estimated BMR.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            return@AscendCard
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "Starting Weight",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = stats.startingWeightKg?.let { WorkoutMath.formatWeight(it, unit) } ?: "—",
                    style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.SemiBold
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "Current Weight",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stats.currentWeightKg?.let { WorkoutMath.formatWeight(it, unit) } ?: "—",
                        style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    stats.weightDeltaKg?.let { deltaKg ->
                        val sign = if (deltaKg >= 0) "+" else ""
                        PillBadge(
                            text = "$sign${WorkoutMath.formatWeight(deltaKg, unit)}",
                            backgroundColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "BMI",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = stats.bmi?.let {
                        "${"%.1f".format(it)} (${stats.bmiCategory ?: ""})"
                    } ?: "—",
                    style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.Medium
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "Est. BMR",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = stats.estimatedBmrKcal?.let { "$it kcal/day" } ?: "—",
                    style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Composable
private fun AnalyticsAndHistoryTab(
    bodyStats: BodyStatsSummaryUi,
    overview: ProgressOverviewUi,
    sessionSummaries: List<SessionHistoryItemUi>,
    unit: WeightUnit,
    onToggleDeload: (Boolean) -> Unit,
    onResetMesocycle: () -> Unit,
    onInspectSession: (WorkoutSessionWithSets) -> Unit,
    onEditPhysiqueProfile: () -> Unit
) {
    val dateFormatter = remember { SimpleDateFormat("EEE, MMM d • h:mm a", Locale.US) }

    val activeRecovery = remember(overview.muscleReadiness) {
        overview.muscleReadiness.filter { it.hoursSinceLastTrained != null }.sortedBy { it.readinessPercent }
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "body_stats", contentType = "body_stats") {
            BodyStatsSummaryCard(
                stats = bodyStats,
                unit = unit,
                onEditProfile = onEditPhysiqueProfile
            )
        }

        item(key = "workout_totals", contentType = "workout_totals") {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatTile(
                    label = "Workouts",
                    value = overview.totalWorkouts.toString(),
                    modifier = Modifier.weight(1f)
                )
                StatTile(
                    label = "Total PRs",
                    value = overview.totalPrs.toString(),
                    accentColor = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (overview.totalPrs > 0) {
            item(key = "pr_breakdown", contentType = "pr_breakdown") {
                AscendCard {
                    Text("PR Breakdown", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PillBadge(
                            text = "${overview.oneRmPrs} 1RM/Peak",
                            backgroundColor = MaterialTheme.colorScheme.tertiaryContainer,
                            contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                        PillBadge(
                            text = "${overview.repPrs} Rep PR",
                            backgroundColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        PillBadge(
                            text = "${overview.volumePrs} Vol PR",
                            backgroundColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }
        }

        item(key = "lifetime_volume", contentType = "lifetime_volume") {
            StatTile(
                label = "Lifetime Working Volume",
                value = WorkoutMath.formatWeight(overview.totalVolumeKg, unit),
                accentColor = MaterialTheme.colorScheme.secondary
            )
        }

        item(key = "consistency", contentType = "consistency") {
            ConsistencyHeatmapCard(consistency = overview.consistency)
        }

        item(key = "mesocycle", contentType = "mesocycle") {
            MesocycleStatusCard(
                status = overview.mesocycleStatus,
                onToggleDeload = onToggleDeload,
                onResetBlock = onResetMesocycle
            )
        }

        item(key = "weekly_volume", contentType = "weekly_volume") {
            AscendCard {
                Text("Weekly Volume (${unit.label})", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(10.dp))
                TrendLineChart(
                    points = overview.weeklyVolumePoints,
                    lineColor = MaterialTheme.colorScheme.primary,
                    unitSuffix = " ${unit.label}"
                )
            }
        }

        if (overview.weeklyHardSetsByMuscle.isNotEmpty()) {
            item(key = "hard_sets", contentType = "hard_sets") {
                val maxSets = remember(overview.weeklyHardSetsByMuscle) {
                    (overview.weeklyHardSetsByMuscle.maxOfOrNull { it.setCount } ?: 1).coerceAtLeast(1)
                }
                AscendCard {
                    Text(
                        "Weekly Hard Sets (Last 7 Days)",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(Modifier.height(8.dp))
                    overview.weeklyHardSetsByMuscle.forEach { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = item.muscleGroup.displayName,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.width(100.dp)
                            )
                            LinearProgressIndicator(
                                progress = { item.setCount.toFloat() / maxSets.toFloat() },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(8.dp),
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
                            )
                            Text(
                                text = pluralStringResource(R.plurals.set_count, item.setCount, item.setCount),
                                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }

        if (activeRecovery.isNotEmpty()) {
            item(key = "readiness", contentType = "readiness") {
                MuscleReadinessCard(statuses = activeRecovery)
            }
        }

        item(key = "history_heading", contentType = "history_heading") {
            Text(
                text = "Workout History",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        if (sessionSummaries.isEmpty()) {
            item(key = "empty_history", contentType = "empty_history") {
                AscendCard {
                    Text(
                        "No completed workouts yet. Finish your first session in the Workout tab!",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(
                items = sessionSummaries,
                key = { it.sessionWithSets.session.id },
                contentType = { "session_history" }
            ) { item ->
                val sw = item.sessionWithSets
                val durationSec = item.durationSeconds
                val prCount = item.prCount
                val completedSets = item.completedSets
                AscendCard(modifier = Modifier.clickable { onInspectSession(sw) }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = sw.session.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = dateFormatter.format(Date(sw.session.startedAt)),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (prCount > 0) {
                            PillBadge(
                                text = "$prCount PR",
                                backgroundColor = MaterialTheme.colorScheme.tertiaryContainer,
                                contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        Text(
                            text = WorkoutMath.formatDurationSeconds(durationSec),
                            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = WorkoutMath.formatWeight(sw.session.totalVolumeKg, unit),
                            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Text(
                            text = pluralStringResource(R.plurals.set_count, completedSets, completedSets),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SessionDetailSheet(
    sessionWithSets: WorkoutSessionWithSets,
    unit: WeightUnit,
    onDelete: () -> Unit
) {
    val grouped = remember(sessionWithSets.sets) {
        sessionWithSets.sets
            .groupBy { it.set.exerciseOrder to it.exercise }
            .mapValues { (_, sets) -> sets.sortedBy { it.set.setNumber } }
            .entries
            .sortedBy { it.key.first }
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(sessionWithSets.session.name, style = MaterialTheme.typography.titleLarge)
                Text(
                    "Volume: ${WorkoutMath.formatWeight(sessionWithSets.session.totalVolumeKg, unit)}",
                    color = MaterialTheme.colorScheme.primary
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    Icons.Rounded.DeleteOutline,
                    contentDescription = "Delete session",
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
        if (sessionWithSets.session.notes.isNotBlank()) {
            Text(sessionWithSets.session.notes, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        LazyColumn(
            modifier = Modifier.height(340.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(
                items = grouped,
                key = { "${it.key.first}_${it.key.second.id}" },
                contentType = { "session_exercise_detail" }
            ) { entry ->
                AscendCard(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh) {
                    Text(
                        entry.key.second.name,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(4.dp))
                    entry.value.forEachIndexed { idx, sw ->
                        val s = sw.set
                        val ex = sw.exercise
                        val prefix = if (s.isWarmup) "W" else "${idx + 1}"
                        val prTags = buildList {
                            if (s.isPr) add(if (ex.trackingType == ExerciseTrackingType.WEIGHT_REPS) "1RM" else "PR")
                            if (s.isRepPr) add("REP")
                            if (s.isVolumePr) add("VOL")
                        }
                        val prTag = if (prTags.isNotEmpty()) "  ★ ${prTags.joinToString("·")}" else ""
                        val metricDesc = when (ex.trackingType) {
                            ExerciseTrackingType.TIMED -> {
                                val load = if (s.weightKg > 0.0) "+${WorkoutMath.formatWeight(s.weightKg, unit)} · " else ""
                                "$load${s.durationSeconds ?: 0}s"
                            }
                            ExerciseTrackingType.CARDIO -> {
                                val dist = WorkoutMath.formatDistance(s.distanceMeters ?: 0.0, unit)
                                val dur = WorkoutMath.formatDurationSeconds((s.durationSeconds ?: 0).toLong())
                                "$dist · $dur"
                            }
                            ExerciseTrackingType.WEIGHT_REPS ->
                                "${WorkoutMath.formatWeight(s.weightKg, unit)} × ${s.reps} reps"
                        }
                        Text(
                            text = "Set $prefix: $metricDesc$prTag",
                            color = if (s.isCompleted) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(14.dp))
    }
}

@Composable
private fun BodyMetricsTab(
    bodyStats: BodyStatsSummaryUi,
    metrics: List<BodyMetricEntity>,
    unit: WeightUnit,
    todayWaterTotalMl: Int,
    dailyWaterGoalMl: Int,
    waterReminderEnabled: Boolean,
    nextWaterReminderLabel: String?,
    onQuickLogWater: (Int) -> Unit,
    onOpenWaterCalculator: () -> Unit,
    onOpenLogDialog: () -> Unit,
    onEditPhysiqueProfile: () -> Unit,
    onDeleteMetric: (Long) -> Unit
) {
    val shortFmt = remember { SimpleDateFormat("MM/dd", Locale.US) }
    val fullFmt = remember { SimpleDateFormat("MMM d, yyyy", Locale.US) }

    val weightPoints = remember(metrics, unit) {
        metrics
            .filter { it.weightKg != null }
            .sortedBy { it.recordedAt }
            .takeLast(16)
            .map {
                ChartPoint(
                    label = shortFmt.format(Date(it.recordedAt)),
                    value = WorkoutMath.toDisplayWeight(it.weightKg!!, unit)
                )
            }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "body_stats", contentType = "body_stats") {
            BodyStatsSummaryCard(
                stats = bodyStats,
                unit = unit,
                onEditProfile = onEditPhysiqueProfile
            )
        }

        item(key = "hydration_card", contentType = "hydration_card") {
            HydrationTrackerCard(
                todayTotalMl = todayWaterTotalMl,
                dailyGoalMl = dailyWaterGoalMl,
                unit = unit,
                reminderEnabled = waterReminderEnabled,
                nextReminderLabel = nextWaterReminderLabel,
                onQuickAddMl = onQuickLogWater,
                onOpenCalculator = onOpenWaterCalculator
            )
        }

        item(key = "log_measurements", contentType = "log_measurements") {
            Button(
                onClick = onOpenLogDialog,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Log Bodyweight & Measurements")
            }
        }

        item(key = "weight_trend", contentType = "weight_trend") {
            AscendCard {
                Text("Bodyweight Trend (${unit.label})", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(10.dp))
                TrendLineChart(
                    points = weightPoints,
                    lineColor = MaterialTheme.colorScheme.primary,
                    unitSuffix = " ${unit.label}"
                )
            }
        }

        if (metrics.isEmpty()) {
            item(key = "empty_metrics", contentType = "empty_metrics") {
                AscendCard {
                    Text(
                        "No body measurements logged yet.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(
                items = metrics,
                key = { it.id },
                contentType = { "body_metric" }
            ) { m ->
                AscendCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = fullFmt.format(Date(m.recordedAt)),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(4.dp))
                            val parts = buildList {
                                m.weightKg?.let { add("Weight: ${WorkoutMath.formatWeight(it, unit)}") }
                                m.bodyFatPercent?.let { add("BF: ${"%.1f".format(it)}%") }
                                m.waistCm?.let { add("Waist: ${WorkoutMath.formatLength(it, unit)}") }
                                m.chestCm?.let { add("Chest: ${WorkoutMath.formatLength(it, unit)}") }
                                m.armCm?.let { add("Arm: ${WorkoutMath.formatLength(it, unit)}") }
                                m.thighCm?.let { add("Thigh: ${WorkoutMath.formatLength(it, unit)}") }
                            }
                            Text(
                                text = parts.joinToString(" • ").ifBlank { "Entry" },
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Medium
                            )
                            if (m.notes.isNotBlank()) {
                                Text(
                                    m.notes,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                        IconButton(onClick = { onDeleteMetric(m.id) }) {
                            Icon(
                                Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LogBodyMetricDialog(
    unit: WeightUnit,
    onDismiss: () -> Unit,
    onSave: (Double?, Float?, Double?, Double?, Double?, Double?, String) -> Unit
) {
    var weight by remember { mutableStateOf("") }
    var bodyFat by remember { mutableStateOf("") }
    var waist by remember { mutableStateOf("") }
    var chest by remember { mutableStateOf("") }
    var arm by remember { mutableStateOf("") }
    var thigh by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        title = { Text("Log Body Metrics") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = weight,
                        onValueChange = { weight = it },
                        label = { Text("Weight (${unit.label})") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = bodyFat,
                        onValueChange = { bodyFat = it },
                        label = { Text("Body Fat %") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = waist,
                        onValueChange = { waist = it },
                        label = { Text("Waist (${unit.lengthLabel})") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = chest,
                        onValueChange = { chest = it },
                        label = { Text("Chest (${unit.lengthLabel})") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = arm,
                        onValueChange = { arm = it },
                        label = { Text("Arm (${unit.lengthLabel})") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = thigh,
                        onValueChange = { thigh = it },
                        label = { Text("Thigh (${unit.lengthLabel})") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        weight.toDoubleOrNull(),
                        bodyFat.toFloatOrNull(),
                        waist.toDoubleOrNull(),
                        chest.toDoubleOrNull(),
                        arm.toDoubleOrNull(),
                        thigh.toDoubleOrNull(),
                        notes
                    )
                }
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun ConsistencyHeatmapCard(consistency: ConsistencySummary) {
    val weekProgress = (consistency.workoutsThisWeek.toFloat() / consistency.weeklyGoal.toFloat())
        .coerceIn(0f, 1f)
    AscendCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Consistency & Streak", style = MaterialTheme.typography.titleMedium)
            PillBadge(
                text = "${consistency.weeklyStreakCount}w streak",
                backgroundColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "This week: ${consistency.workoutsThisWeek} / ${consistency.weeklyGoal} workouts",
                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "${consistency.activeDaysLast84} active days (12 wk)",
                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.primary
            )
        }
        Spacer(Modifier.height(6.dp))
        LinearProgressIndicator(
            progress = { weekProgress },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(999.dp)),
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
        )
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.padding(end = 4.dp)
            ) {
                listOf("M", "", "W", "", "F", "", "S").forEach { lbl ->
                    Box(
                        modifier = Modifier.size(14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = lbl,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            val surfaceHighColor = MaterialTheme.colorScheme.surfaceContainerHigh
            val primaryColor = MaterialTheme.colorScheme.primary
            val level2Color = primaryColor.copy(alpha = 0.65f)
            val level1Color = primaryColor.copy(alpha = 0.35f)
            val weeks = consistency.heatmapWeeks
            Spacer(
                modifier = Modifier
                    .weight(1f)
                    .height(122.dp)
                    .drawWithCache {
                        val cellPx = 14.dp.toPx()
                        val gapPx = 4.dp.toPx()
                        val corner = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                        val cellSize = Size(cellPx, cellPx)
                        val topOffsetBase = ((size.height - (cellPx * 7 + gapPx * 6)) / 2f).coerceAtLeast(0f)
                        onDrawBehind {
                            val weekCount = weeks.size.coerceAtLeast(1)
                            val colStep = (size.width - gapPx * (weekCount - 1)) / weekCount.toFloat()
                            for (w in weeks.indices) {
                                val weekDays = weeks[w]
                                val cellLeft = w * (colStep + gapPx) + ((colStep - cellPx) / 2f).coerceAtLeast(0f)
                                for (d in weekDays.indices) {
                                    val color = when (weekDays[d].intensityLevel) {
                                        3 -> primaryColor
                                        2 -> level2Color
                                        1 -> level1Color
                                        else -> surfaceHighColor
                                    }
                                    drawRoundRect(
                                        color = color,
                                        topLeft = Offset(cellLeft, topOffsetBase + d * (cellPx + gapPx)),
                                        size = cellSize,
                                        cornerRadius = corner
                                    )
                                }
                            }
                        }
                    }
            )
        }
    }
}

@Composable
private fun MesocycleStatusCard(
    status: MesocycleStatus,
    onToggleDeload: (Boolean) -> Unit,
    onResetBlock: () -> Unit
) {
    AscendCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                Text("Mesocycle & Deload", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(2.dp))
                Text(
                    text = status.summaryText,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (status.deloadSuggested || status.deloadModeActive) {
                        MaterialTheme.colorScheme.tertiary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }
            Switch(
                checked = status.deloadModeActive,
                onCheckedChange = onToggleDeload
            )
        }
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (status.recentAvgRpe != null) {
                    "14d Avg RPE: ${"%.1f".format(status.recentAvgRpe)}"
                } else {
                    "Log RPE on sets for fatigue tracking"
                },
                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            TextButton(onClick = onResetBlock) {
                Text("Start Block Wk 1")
            }
        }
    }
}

@Composable
private fun MuscleReadinessCard(statuses: List<MuscleRecoveryStatus>) {
    AscendCard {
        Text("Muscle Readiness", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        statuses.forEach { st ->
            val barColor = when (st.level) {
                RecoveryLevel.READY -> MaterialTheme.colorScheme.primary
                RecoveryLevel.RECOVERING -> MaterialTheme.colorScheme.secondary
                RecoveryLevel.FATIGUED -> MaterialTheme.colorScheme.error
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = st.muscleGroup.displayName,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.width(96.dp)
                )
                LinearProgressIndicator(
                    progress = { (st.readinessPercent / 100f).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .weight(1f)
                        .height(8.dp)
                        .clip(RoundedCornerShape(999.dp)),
                    color = barColor,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
                )
                Text(
                    text = "${st.readinessPercent}%",
                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                    color = barColor
                )
            }
        }
    }
}
