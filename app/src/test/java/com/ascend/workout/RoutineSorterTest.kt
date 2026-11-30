package com.ascend.workout

import com.ascend.workout.data.local.entity.RoutineTemplateEntity
import com.ascend.workout.data.local.entity.RoutineWithExercises
import com.ascend.workout.domain.util.RoutineSorter
import org.junit.Assert.assertEquals
import org.junit.Test

class RoutineSorterTest {
    private fun fakeRoutine(id: Long, name: String, createdAt: Long = id * 100L): RoutineWithExercises {
        return RoutineWithExercises(
            routine = RoutineTemplateEntity(id = id, name = name, createdAt = createdAt, updatedAt = createdAt),
            exercises = emptyList()
        )
    }

    @Test
    fun `sorts explicit Day numbers in ascending order`() {
        val list = listOf(
            fakeRoutine(1, "Day 3 - Legs"),
            fakeRoutine(2, "Day 1 - Push"),
            fakeRoutine(3, "Day 2 - Pull")
        )
        val sorted = RoutineSorter.sortByDay(list).map { it.routine.name }
        assertEquals(listOf("Day 1 - Push", "Day 2 - Pull", "Day 3 - Legs"), sorted)
    }

    @Test
    fun `sorts weekdays Mon to Sun`() {
        val list = listOf(
            fakeRoutine(1, "Friday - Lower"),
            fakeRoutine(2, "Monday - Upper"),
            fakeRoutine(3, "Wednesday - Conditioning")
        )
        val sorted = RoutineSorter.sortByDay(list).map { it.routine.name }
        assertEquals(listOf("Monday - Upper", "Wednesday - Conditioning", "Friday - Lower"), sorted)
    }

    @Test
    fun `sorts classic Push Pull Legs split in order`() {
        val list = listOf(
            fakeRoutine(1, "Leg Day (Squat & Hinge)"),
            fakeRoutine(2, "Pull Day (Back & Biceps)"),
            fakeRoutine(3, "Push Day (Strength & Hypertrophy)")
        )
        val sorted = RoutineSorter.sortByDay(list).map { it.routine.name }
        assertEquals(
            listOf(
                "Push Day (Strength & Hypertrophy)",
                "Pull Day (Back & Biceps)",
                "Leg Day (Squat & Hinge)"
            ),
            sorted
        )
    }
}
