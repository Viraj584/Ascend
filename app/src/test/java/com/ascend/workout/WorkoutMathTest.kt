package com.ascend.workout

import com.ascend.workout.domain.model.BiologicalSex
import com.ascend.workout.domain.model.Equipment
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

    @Test
    fun `estimatedOneRepMaxKg caps high rep distortion and adjusts for RPE`() {
        val cappedAt15 = WorkoutMath.estimatedOneRepMaxKg(100.0, 15)
        val thirtyReps = WorkoutMath.estimatedOneRepMaxKg(100.0, 30)
        assertEquals(150.0, cappedAt15, 0.01)
        assertEquals(cappedAt15, thirtyReps, 0.001)

        // 8 reps @ RPE 8.0 => 2 RIR => 10 effective reps => 133.33 kg
        assertEquals(133.33, WorkoutMath.estimatedOneRepMaxKg(100.0, 8, rpe = 8.0f), 0.05)
        // 1 rep @ RPE 10.0 => exact load
        assertEquals(100.0, WorkoutMath.estimatedOneRepMaxKg(100.0, 1, rpe = 10.0f), 0.001)
    }

    @Test
    fun `effectiveLoadKg includes bodyweight for bodyweight exercises`() {
        assertEquals(80.0, WorkoutMath.effectiveLoadKg(0.0, Equipment.BODYWEIGHT, 80.0), 0.01)
        assertEquals(95.0, WorkoutMath.effectiveLoadKg(15.0, Equipment.BODYWEIGHT, 80.0), 0.01)
        assertEquals(60.0, WorkoutMath.effectiveLoadKg(60.0, Equipment.BARBELL, 80.0), 0.01)
    }

    @Test
    fun `formatWeightNumber snaps metric imperial round trip cleanly`() {
        val storedKg = WorkoutMath.toCanonicalKg(135.0, WeightUnit.LBS)
        assertEquals("135", WorkoutMath.formatWeightNumber(storedKg, WeightUnit.LBS))
        // Slightly drifted 61.2 kg -> 134.92 lbs snaps cleanly to 135 lbs
        assertEquals("135", WorkoutMath.formatWeightNumber(61.2, WeightUnit.LBS))
        assertEquals("22.5", WorkoutMath.formatWeightNumber(WorkoutMath.toCanonicalKg(22.5, WeightUnit.LBS), WeightUnit.LBS))
        assertEquals("100.25", WorkoutMath.formatWeightNumber(100.25, WeightUnit.KG))
    }

    @Test
    fun `distance conversion and formatting work for km and miles`() {
        val meters = WorkoutMath.toCanonicalMeters(3.0, WeightUnit.LBS) // 3 miles
        assertEquals(4828.0, meters, 1.0)
        assertEquals("3 mi", WorkoutMath.formatDistance(meters, WeightUnit.LBS))
        assertEquals("2.5 km", WorkoutMath.formatDistance(2500.0, WeightUnit.KG))
    }
}
