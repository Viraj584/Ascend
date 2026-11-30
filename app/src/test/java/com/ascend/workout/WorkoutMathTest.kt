package com.ascend.workout

import com.ascend.workout.domain.model.BiologicalSex
import com.ascend.workout.domain.model.WeightUnit
import com.ascend.workout.domain.util.WorkoutMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class WorkoutMathTest {
    @Test
    fun `weight conversion round trips cleanly`() {
        val kg = 100.0
        val lbs = WorkoutMath.toDisplayWeight(kg, WeightUnit.LBS)
        val backToKg = WorkoutMath.toCanonicalKg(lbs, WeightUnit.LBS)
        assertEquals(kg, backToKg, 0.001)
    }

    @Test
    fun `formatWeightNumber omits trailing zero`() {
        assertEquals("80", WorkoutMath.formatWeightNumber(80.0, WeightUnit.KG))
        assertEquals("82.5", WorkoutMath.formatWeightNumber(82.5, WeightUnit.KG))
    }

    @Test
    fun `estimatedOneRepMaxKg applies Epley formula`() {
        assertEquals(100.0, WorkoutMath.estimatedOneRepMaxKg(100.0, 1), 0.01)
        // 100 * (1 + 10/30) = 133.33
        assertEquals(133.33, WorkoutMath.estimatedOneRepMaxKg(100.0, 10), 0.05)
        assertEquals(0.0, WorkoutMath.estimatedOneRepMaxKg(0.0, 10), 0.001)
    }

    @Test
    fun `formatDurationSeconds formats mmss and hhmmss`() {
        assertEquals("01:30", WorkoutMath.formatDurationSeconds(90))
        assertEquals("1:02:05", WorkoutMath.formatDurationSeconds(3725))
    }

    @Test
    fun `height feet inches converts to cm and back`() {
        val cm = WorkoutMath.feetInchesToCm(5, 11.0)
        assertEquals(180.34, cm, 0.05)
        val (ft, inc) = WorkoutMath.cmToFeetAndInches(cm)
        assertEquals(5, ft)
        assertEquals(11, inc)
    }

    @Test
    fun `bmi and bmr calculations validate inputs`() {
        val bmi = WorkoutMath.calculateBmi(78.0, 182.0)
        assertNotNull(bmi)
        assertEquals(23.55, bmi!!, 0.05)
        assertEquals("Normal", WorkoutMath.bmiCategory(bmi))

        val bmrMale = WorkoutMath.estimatedBmrKcal(78.0, 182.0, 27, BiologicalSex.MALE)
        // 10*78 + 6.25*182 - 5*27 + 5 = 780 + 1137.5 - 135 + 5 = 1787.5 -> 1788
        assertEquals(1788, bmrMale)
        assertNull(WorkoutMath.calculateBmi(null, 180.0))
    }
}
