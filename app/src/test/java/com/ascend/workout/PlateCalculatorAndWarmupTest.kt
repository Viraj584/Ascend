package com.ascend.workout

import com.ascend.workout.domain.model.WeightUnit
import com.ascend.workout.domain.util.PlateCalculator
import com.ascend.workout.domain.util.PlateCount
import com.ascend.workout.domain.util.WarmupGenerator
import com.ascend.workout.domain.util.WorkoutMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlateCalculatorAndWarmupTest {

    @Test
    fun `calculates 100kg barbell plate breakdown cleanly`() {
        val result = PlateCalculator.calculate(100.0, WeightUnit.KG)
        assertTrue(result.isExact)
        assertEquals(100.0, result.achievableWeight, 0.01)
        assertEquals(listOf(PlateCount(25.0, 1), PlateCount(15.0, 1)), result.platesPerSide)
    }

    @Test
    fun `calculates 225lbs barbell plate breakdown as two 45s per side`() {
        val result = PlateCalculator.calculate(225.0, WeightUnit.LBS)
        assertTrue(result.isExact)
        assertEquals(225.0, result.achievableWeight, 0.01)
        assertEquals(listOf(PlateCount(45.0, 2)), result.platesPerSide)
    }

    @Test
    fun `handles empty bar or weight below bar cleanly`() {
        val empty = PlateCalculator.calculate(15.0, WeightUnit.KG, barWeight = 20.0)
        assertEquals(20.0, empty.achievableWeight, 0.01)
        assertTrue(empty.platesPerSide.isEmpty())
    }

    @Test
    fun `reports nearest loadable weight when exact plate match unavailable`() {
        val odd = PlateCalculator.calculate(61.0, WeightUnit.KG, barWeight = 20.0)
        assertFalse(odd.isExact)
        assertEquals(60.0, odd.achievableWeight, 0.01)
    }

    @Test
    fun `generates ascending warmup sets in canonical kg`() {
        val plans = WarmupGenerator.generate(workingWeightKg = 100.0, unit = WeightUnit.KG)
        assertEquals(4, plans.size)
        assertEquals(20.0, plans.first().weightKg, 0.1)
        for (i in 1 until plans.size) {
            assertTrue(plans[i].weightKg > plans[i - 1].weightKg)
            assertTrue(plans[i].weightKg < 100.0)
        }
    }

    @Test
    fun `generates lbs warmup sets converted to canonical kg`() {
        val workingKg = WorkoutMath.toCanonicalKg(225.0, WeightUnit.LBS)
        val plans = WarmupGenerator.generate(workingWeightKg = workingKg, unit = WeightUnit.LBS)
        assertTrue(plans.size >= 3)
        assertEquals(45.0, WorkoutMath.toDisplayWeight(plans.first().weightKg, WeightUnit.LBS), 0.1)
    }
}
