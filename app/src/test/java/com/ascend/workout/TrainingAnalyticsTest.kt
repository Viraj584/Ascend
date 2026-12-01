package com.ascend.workout

import com.ascend.workout.data.local.entity.ExerciseEntity
import com.ascend.workout.data.local.entity.WorkoutSessionEntity
import com.ascend.workout.data.local.entity.WorkoutSessionWithSets
import com.ascend.workout.data.local.entity.WorkoutSetEntity
import com.ascend.workout.domain.analytics.RecoveryLevel
import com.ascend.workout.domain.analytics.TrainingAnalytics
import com.ascend.workout.domain.model.Equipment
import com.ascend.workout.domain.model.MuscleGroup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class TrainingAnalyticsTest {
    private val zone = ZoneId.of("UTC")
    private val bench = ExerciseEntity(id = 1L, name = "Bench Press", muscleGroup = MuscleGroup.CHEST, equipment = Equipment.BARBELL)
    private val row = ExerciseEntity(id = 2L, name = "Barbell Row", muscleGroup = MuscleGroup.BACK, equipment = Equipment.BARBELL)

    private fun makeSession(
        id: Long,
        startedAt: Long,
        exercise: ExerciseEntity = bench,
        setCount: Int = 4,
        rpe: Float? = 8.0f,
        volumeKg: Double = 3200.0
    ): WorkoutSessionWithSets {
        val sets = (1..setCount).map { num ->
            com.ascend.workout.data.local.entity.WorkoutSetWithExercise(
                set = WorkoutSetEntity(
                    id = id * 100 + num,
                    sessionId = id,
                    exerciseId = exercise.id,
                    exerciseOrder = 0,
                    setNumber = num,
                    weightKg = 80.0,
                    reps = 10,
                    rpe = rpe,
                    isCompleted = true,
                    completedAt = startedAt + 1800_000L
                ),
                exercise = exercise
            )
        }
        return WorkoutSessionWithSets(
            session = WorkoutSessionEntity(
                id = id,
                name = "Session $id",
                startedAt = startedAt,
                finishedAt = startedAt + 3600_000L,
                totalVolumeKg = volumeKg
            ),
            sets = sets
        )
    }

    @Test
    fun `computeConsistencySummary builds 12x7 heatmap and weekly streak`() {
        val wednesdayThisWeek = ZonedDateTime.of(2026, 12, 2, 10, 0, 0, 0, zone)
        val nowMillis = wednesdayThisWeek.toInstant().toEpochMilli()

        val monThisWeek = wednesdayThisWeek.minusDays(2).toInstant().toEpochMilli()
        val tueThisWeek = wednesdayThisWeek.minusDays(1).toInstant().toEpochMilli()
        val monLastWeek = wednesdayThisWeek.minusWeeks(1).minusDays(2).toInstant().toEpochMilli()
        val thuLastWeek = wednesdayThisWeek.minusWeeks(1).plusDays(1).toInstant().toEpochMilli()
        val monTwoWeeksAgo = wednesdayThisWeek.minusWeeks(2).minusDays(2).toInstant().toEpochMilli()
        val friTwoWeeksAgo = wednesdayThisWeek.minusWeeks(2).plusDays(2).toInstant().toEpochMilli()

        val sessions = listOf(
            makeSession(1, monThisWeek),
            makeSession(2, tueThisWeek),
            makeSession(3, monLastWeek),
            makeSession(4, thuLastWeek),
            makeSession(5, monTwoWeeksAgo),
            makeSession(6, friTwoWeeksAgo)
        )

        val summary = TrainingAnalytics.computeConsistencySummary(
            sessions = sessions,
            weeklyGoal = 2,
            nowMillis = nowMillis,
            zoneId = zone
        )

        assertEquals(12, summary.heatmapWeeks.size)
        assertTrue(summary.heatmapWeeks.all { it.size == 7 })
        assertEquals(2, summary.workoutsThisWeek)
        assertEquals(3, summary.weeklyStreakCount)
        assertEquals(6, summary.activeDaysLast84)
    }

    @Test
    fun `computeMuscleReadiness distinguishes fatigued vs recovered muscles`() {
        val now = 1_750_000_000_000L
        val sixHoursAgo = now - (6L * 3_600_000L)
        val seventyHoursAgo = now - (70L * 3_600_000L)

        val sessions = listOf(
            makeSession(1, sixHoursAgo, exercise = bench, setCount = 8),
            makeSession(2, seventyHoursAgo, exercise = row, setCount = 4)
        )

        val statuses = TrainingAnalytics.computeMuscleReadiness(sessions, nowMillis = now)
            .associateBy { it.muscleGroup }

        assertEquals(RecoveryLevel.FATIGUED, statuses[MuscleGroup.CHEST]?.level)
        assertEquals(RecoveryLevel.READY, statuses[MuscleGroup.BACK]?.level)
        assertEquals(100, statuses[MuscleGroup.QUADS]?.readinessPercent)
    }

    @Test
    fun `computeMesocycleStatus recommends deload on high fatigue or week 4`() {
        val now = ZonedDateTime.of(2026, 12, 1, 12, 0, 0, 0, zone).toInstant().toEpochMilli()
        val threeDaysAgo = now - (3L * 24L * 3_600_000L)
        val oneDayAgo = now - (24L * 3_600_000L)

        val highFatigueSessions = listOf(
            makeSession(1, threeDaysAgo, rpe = 9.5f),
            makeSession(2, oneDayAgo, rpe = 9.0f)
        )
        val status = TrainingAnalytics.computeMesocycleStatus(
            sessions = highFatigueSessions,
            blockStartMillis = now - (7L * 24L * 3_600_000L),
            deloadModeActive = false,
            nowMillis = now,
            zoneId = zone
        )
        assertTrue(status.deloadSuggested)
        assertEquals(2, status.highRpeSessionCount)

        val fresh = TrainingAnalytics.computeMesocycleStatus(
            sessions = listOf(makeSession(10, oneDayAgo, rpe = 7.5f)),
            blockStartMillis = now - (2L * 24L * 3_600_000L),
            deloadModeActive = false,
            nowMillis = now,
            zoneId = zone
        )
        assertFalse(fresh.deloadSuggested)
        assertEquals(1, fresh.blockWeek)
    }
}
