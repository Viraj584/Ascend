package com.ascend.workout

import com.ascend.workout.data.local.entity.ExerciseEntity
import com.ascend.workout.domain.ai.AiParseResult
import com.ascend.workout.domain.ai.AiPromptConfig
import com.ascend.workout.domain.ai.AiRoutineCodec
import com.ascend.workout.domain.model.Equipment
import com.ascend.workout.domain.model.MuscleGroup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AiRoutineCodecTest {
    private val sampleCatalog = listOf(
        ExerciseEntity(
            id = 1,
            name = "Barbell Bench Press",
            muscleGroup = MuscleGroup.CHEST,
            equipment = Equipment.BARBELL
        ),
        ExerciseEntity(
            id = 2,
            name = "Lat Pulldown",
            muscleGroup = MuscleGroup.BACK,
            equipment = Equipment.CABLE
        )
    )

    @Test
    fun `buildPrompt includes goal, days and existing library`() {
        val prompt = AiRoutineCodec.buildPrompt(
            config = AiPromptConfig(goal = "Strength", daysPerWeek = 3, sessionMinutes = 45),
            existingExercises = sampleCatalog
        )
        assertTrue(prompt.contains("Strength"))
        assertTrue(prompt.contains("3-day"))
        assertTrue(prompt.contains("Barbell Bench Press"))
        assertTrue(prompt.contains("\"schemaVersion\": 1"))
    }

    @Test
    fun `parseAndValidate strips markdown fences and matches existing plus flags custom`() {
        val raw = """
            Here is your routine:
            ```json
            {
              "schemaVersion": 1,
              "routines": [
                {
                  "name": "Upper Power",
                  "splitTag": "Upper/Lower",
                  "description": "Heavy upper body",
                  "exercises": [
                    {
                      "name": "barbell bench press",
                      "muscleGroup": "CHEST",
                      "equipment": "BARBELL",
                      "sets": 4,
                      "repMin": 5,
                      "repMax": 6,
                      "restSeconds": 150
                    },
                    {
                      "name": "Meadows Row",
                      "muscleGroup": "BACK",
                      "equipment": "BARBELL",
                      "sets": 3,
                      "repMin": 10,
                      "repMax": 12,
                      "restSeconds": 90
                    }
                  ]
                }
              ]
            }
            ```
        """.trimIndent()

        val result = AiRoutineCodec.parseAndValidate(raw, sampleCatalog)
        assertTrue(result is AiParseResult.Success)
        val success = result as AiParseResult.Success
        assertEquals(1, success.routines.size)
        val routine = success.routines.first()
        assertEquals(2, routine.exercises.size)
        assertFalse(routine.exercises[0].willCreateCustomExercise)
        assertEquals(1L, routine.exercises[0].matchedExistingId)
        assertTrue(routine.exercises[1].willCreateCustomExercise)
        assertEquals(MuscleGroup.BACK, routine.exercises[1].muscleGroup)
    }

    @Test
    fun `parseAndValidate returns error on invalid json`() {
        val result = AiRoutineCodec.parseAndValidate("not valid json at all", sampleCatalog)
        assertTrue(result is AiParseResult.Error)
    }

    @Test
    fun `parseAndValidate preserves valid supersetGroup and ignores out of range values`() {
        val raw = """
            {
              "schemaVersion": 1,
              "routines": [
                {
                  "name": "Arms Superset",
                  "exercises": [
                    { "name": "Barbell Bench Press", "supersetGroup": 1 },
                    { "name": "Lat Pulldown", "supersetGroup": 99 }
                  ]
                }
              ]
            }
        """.trimIndent()
        val result = AiRoutineCodec.parseAndValidate(raw, sampleCatalog) as AiParseResult.Success
        val routine = result.routines.first()
        assertEquals(1, routine.exercises[0].supersetGroup)
        assertEquals(null, routine.exercises[1].supersetGroup)
    }
}
