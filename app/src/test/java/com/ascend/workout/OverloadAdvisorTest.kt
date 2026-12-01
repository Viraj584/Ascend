package com.ascend.workout

import com.ascend.workout.data.local.entity.ExerciseEntity
import com.ascend.workout.data.local.entity.WorkoutSetEntity
import com.ascend.workout.domain.model.Equipment
import com.ascend.workout.domain.model.MuscleGroup
import com.ascend.workout.domain.model.SetType
import com.ascend.workout.domain.model.WeightUnit
import com.ascend.workout.domain.overload.OverloadAction
import com.ascend.workout.domain.overload.OverloadAdvisor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class OverloadAdvisorTest {
    private val bench = ExerciseEntity(
        id = 1L,
        name = "Barbell Bench Press",
        muscleGroup = MuscleGroup.CHEST,
        equipment = Equipment.BARBELL
    )

    private val pullup = ExerciseEntity(
        id = 2L,
        name = "Pull-Up",
        muscleGroup = MuscleGroup.BACK,
        equipment = Equipment.BODYWEIGHT
    )

    @Test
    fun `returns null when only warmups or incomplete sets exist`() {
        val suggestion = OverloadAdvisor.suggest(
            exercise = bench,
            previousWorkingSets = listOf(
                WorkoutSetEntity(sessionId = 1, exerciseId = 1, exerciseOrder = 0, setNumber = 1, weightKg = 60.0, reps = 10, isWarmup = true, setType = SetType.WARMUP, isCompleted = true),
                WorkoutSetEntity(sessionId = 1, exerciseId = 1, exerciseOrder = 0, setNumber = 2, weightKg = 80.0, reps = 10, isCompleted = false)
            ),
            unit = WeightUnit.KG
        )
        assertNull(suggestion)
    }

    @Test
    fun `increases barbell load when all working sets hit rep cap cleanly`() {
        val sets = listOf(
            WorkoutSetEntity(sessionId = 1, exerciseId = 1, exerciseOrder = 0, setNumber = 1, weightKg = 80.0, reps = 12, rpe = 8.0f, isCompleted = true),
            WorkoutSetEntity(sessionId = 1, exerciseId = 1, exerciseOrder = 0, setNumber = 2, weightKg = 80.0, reps = 12, rpe = 8.5f, isCompleted = true)
        )
        val suggestion = OverloadAdvisor.suggest(bench, sets, targetRepMin = 8, targetRepMax = 12, unit = WeightUnit.KG)
        assertNotNull(suggestion)
        assertEquals(OverloadAction.INCREASE_WEIGHT, suggestion!!.action)
        assertEquals(82.5, suggestion.suggestedWeightKg, 0.01)
        assertEquals(8, suggestion.suggestedReps)
    }

    @Test
    fun `suggests double progression reps when below rep cap`() {
        val sets = listOf(
            WorkoutSetEntity(sessionId = 1, exerciseId = 1, exerciseOrder = 0, setNumber = 1, weightKg = 80.0, reps = 10, rpe = 8.0f, isCompleted = true),
            WorkoutSetEntity(sessionId = 1, exerciseId = 1, exerciseOrder = 0, setNumber = 2, weightKg = 80.0, reps = 9, rpe = 8.5f, isCompleted = true)
        )
        val suggestion = OverloadAdvisor.suggest(bench, sets, targetRepMin = 8, targetRepMax = 12, unit = WeightUnit.KG)
        assertNotNull(suggestion)
        assertEquals(OverloadAction.INCREASE_REPS, suggestion!!.action)
        assertEquals(80.0, suggestion.suggestedWeightKg, 0.01)
        assertEquals(10, suggestion.suggestedReps)
    }

    @Test
    fun `holds load when previous session had maximal rpe`() {
        val sets = listOf(
            WorkoutSetEntity(sessionId = 1, exerciseId = 1, exerciseOrder = 0, setNumber = 1, weightKg = 80.0, reps = 9, rpe = 9.5f, isCompleted = true)
        )
        val suggestion = OverloadAdvisor.suggest(bench, sets, targetRepMin = 8, targetRepMax = 12, unit = WeightUnit.KG)
        assertNotNull(suggestion)
        assertEquals(OverloadAction.HOLD_CONSOLIDATE, suggestion!!.action)
        assertEquals(80.0, suggestion.suggestedWeightKg, 0.01)
        assertEquals(9, suggestion.suggestedReps)
    }

    @Test
    fun `progresses bodyweight exercise by adding reps`() {
        val sets = listOf(
            WorkoutSetEntity(sessionId = 1, exerciseId = 2, exerciseOrder = 0, setNumber = 1, weightKg = 0.0, reps = 8, rpe = 8.0f, isCompleted = true)
        )
        val suggestion = OverloadAdvisor.suggest(pullup, sets, targetRepMin = 6, targetRepMax = 12, unit = WeightUnit.KG)
        assertNotNull(suggestion)
        assertEquals(OverloadAction.INCREASE_REPS, suggestion!!.action)
        assertEquals(9, suggestion.suggestedReps)
    }

    @Test
    fun `deloadMode scales down load and reps for recovery week`() {
        val sets = listOf(
            WorkoutSetEntity(sessionId = 1, exerciseId = 1, exerciseOrder = 0, setNumber = 1, weightKg = 100.0, reps = 10, rpe = 8.5f, isCompleted = true)
        )
        val suggestion = OverloadAdvisor.suggest(bench, sets, targetRepMin = 8, targetRepMax = 12, unit = WeightUnit.KG, deloadMode = true)
        assertNotNull(suggestion)
        assertEquals(OverloadAction.HOLD_CONSOLIDATE, suggestion!!.action)
        assertEquals(75.0, suggestion.suggestedWeightKg, 0.1)
        assertEquals(7, suggestion.suggestedReps)
    }
}
