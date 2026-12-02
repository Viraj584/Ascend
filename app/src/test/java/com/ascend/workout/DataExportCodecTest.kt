package com.ascend.workout

import com.ascend.workout.data.local.entity.BodyMetricEntity
import com.ascend.workout.data.local.entity.ExerciseEntity
import com.ascend.workout.data.local.entity.RoutineExerciseEntity
import com.ascend.workout.data.local.entity.RoutineTemplateEntity
import com.ascend.workout.data.local.entity.RoutineWithExercises
import com.ascend.workout.data.local.entity.RoutineExerciseWithDetails
import com.ascend.workout.data.local.entity.WaterIntakeEntity
import com.ascend.workout.data.local.entity.WorkoutSessionEntity
import com.ascend.workout.data.local.entity.WorkoutSessionWithSets
import com.ascend.workout.data.local.entity.WorkoutSetEntity
import com.ascend.workout.data.local.entity.WorkoutSetWithExercise
import com.ascend.workout.domain.export.BackupDecodeResult
import com.ascend.workout.domain.export.DataExportCodec
import com.ascend.workout.domain.model.Equipment
import com.ascend.workout.domain.model.ExerciseTrackingType
import com.ascend.workout.domain.model.MuscleGroup
import com.ascend.workout.domain.model.RoutineSource
import com.ascend.workout.domain.model.SetType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DataExportCodecTest {

    @Test
    fun `encodeSnapshot and decodeAndValidate round trip cleanly`() {
        val bench = ExerciseEntity(
            id = 1L,
            name = "Barbell Bench Press",
            muscleGroup = MuscleGroup.CHEST,
            equipment = Equipment.BARBELL,
            cueNotes = "Pin height 4",
            trackingType = ExerciseTrackingType.WEIGHT_REPS
        )
        val routine = RoutineWithExercises(
            routine = RoutineTemplateEntity(
                id = 10L,
                name = "Day 1 - Push",
                splitTag = "PPL",
                source = RoutineSource.MANUAL
            ),
            exercises = listOf(
                RoutineExerciseWithDetails(
                    routineExercise = RoutineExerciseEntity(
                        routineId = 10L,
                        exerciseId = 1L,
                        orderIndex = 0,
                        targetSets = 4,
                        targetRepMin = 6,
                        targetRepMax = 8,
                        restSeconds = 120,
                        supersetGroup = 1
                    ),
                    exercise = bench
                )
            )
        )
        val session = WorkoutSessionWithSets(
            session = WorkoutSessionEntity(
                id = 20L,
                name = "Push Session",
                startedAt = 1_700_000_000_000L,
                finishedAt = 1_700_003_600_000L,
                totalVolumeKg = 800.0,
                notes = "Strong session"
            ),
            sets = listOf(
                WorkoutSetWithExercise(
                    set = WorkoutSetEntity(
                        id = 100L,
                        sessionId = 20L,
                        exerciseId = 1L,
                        exerciseOrder = 0,
                        setNumber = 1,
                        weightKg = 100.0,
                        reps = 8,
                        rpe = 8.5f,
                        isCompleted = true,
                        isPr = true,
                        isRepPr = true,
                        isVolumePr = true,
                        setType = SetType.WORKING,
                        supersetGroup = 1,
                        durationSeconds = 45,
                        distanceMeters = 100.0
                    ),
                    exercise = bench
                )
            )
        )
        val metric = BodyMetricEntity(
            id = 5L,
            recordedAt = 1_700_000_000_000L,
            weightKg = 80.5,
            bodyFatPercent = 14.0f,
            notes = "Morning"
        )
        val water = WaterIntakeEntity(
            id = 9L,
            recordedAt = 1_700_001_000_000L,
            amountMl = 500
        )

        val raw = DataExportCodec.encodeSnapshot(
            appVersion = "1.1.0",
            exercises = listOf(bench),
            routines = listOf(routine),
            sessions = listOf(session),
            bodyMetrics = listOf(metric),
            waterLogs = listOf(water)
        )

        val decoded = DataExportCodec.decodeAndValidate(raw)
        assertTrue(decoded is BackupDecodeResult.Success)
        val snap = (decoded as BackupDecodeResult.Success).snapshot
        assertEquals(DataExportCodec.CURRENT_SCHEMA_VERSION, snap.schemaVersion)
        assertEquals(1, snap.exercises.size)
        assertEquals(1, snap.routines.size)
        assertEquals(1, snap.routines.first().exercises.first().supersetGroup)
        assertEquals(1, snap.workoutSessions.size)
        assertEquals("WORKING", snap.workoutSessions.first().sets.first().setType)
        assertTrue(snap.workoutSessions.first().sets.first().isPr)
        assertTrue(snap.workoutSessions.first().sets.first().isRepPr)
        assertTrue(snap.workoutSessions.first().sets.first().isVolumePr)
        assertEquals(45, snap.workoutSessions.first().sets.first().durationSeconds)
        assertEquals("Pin height 4", snap.exercises.first().cueNotes)
        assertEquals(80.5, snap.bodyMetrics.first().weightKg!!, 0.01)
        assertEquals(1, snap.waterLogs.size)
        assertEquals(500, snap.waterLogs.first().amountMl)
    }

    @Test
    fun `decodeAndValidate rejects empty or unsupported schema version`() {
        assertTrue(DataExportCodec.decodeAndValidate("   ") is BackupDecodeResult.Error)
        assertTrue(DataExportCodec.decodeAndValidate("""{"schemaVersion":99,"exercises":[{"id":1,"name":"A","muscleGroup":"CHEST","equipment":"BARBELL","isCustom":false}]}""") is BackupDecodeResult.Error)
    }
}
