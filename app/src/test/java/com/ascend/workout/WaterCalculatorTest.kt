package com.ascend.workout

import com.ascend.workout.domain.model.WeightUnit
import com.ascend.workout.domain.util.WaterCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class WaterCalculatorTest {

    @Test
    fun `calculateDailyGoalMl scales by weight training and climate and snaps to 50 ml`() {
        // 80 kg * 33 = 2640 + 600 (60m workout) + 200 (4 days/wk) = 3440 -> snaps to 3450 ml
        val trainingGoal = WaterCalculator.calculateDailyGoalMl(
            weightKg = 80.0,
            workoutMinutes = 60,
            workoutDaysPerWeek = 4,
            isTrainingDay = true,
            warmClimate = false
        )
        assertEquals(3450, trainingGoal)

        // Rest day drops workout replacement: 2640 + 200 = 2840 -> snaps to 2850 ml
        val restGoal = WaterCalculator.calculateDailyGoalMl(
            weightKg = 80.0,
            workoutMinutes = 60,
            workoutDaysPerWeek = 4,
            isTrainingDay = false,
            warmClimate = false
        )
        assertEquals(2850, restGoal)

        // Warm climate adds 400 ml
        val warmGoal = WaterCalculator.calculateDailyGoalMl(
            weightKg = 80.0,
            workoutMinutes = 60,
            workoutDaysPerWeek = 4,
            isTrainingDay = true,
            warmClimate = true
        )
        assertEquals(3850, warmGoal)

        // Extreme inputs stay safely bounded within [1500, 6000]
        assertEquals(1500, WaterCalculator.calculateDailyGoalMl(weightKg = 30.0, workoutDaysPerWeek = 1, isTrainingDay = false))
        assertEquals(6000, WaterCalculator.calculateDailyGoalMl(weightKg = 200.0, workoutMinutes = 180, warmClimate = true))
    }

    @Test
    fun `fluid ounce conversions and volume formatting respect unit preference`() {
        assertEquals("250 ml", WaterCalculator.formatCupSize(250, WeightUnit.KG))
        assertEquals("2.50 L", WaterCalculator.formatTotalVolume(2500, WeightUnit.KG))
        assertEquals("3.0 L", WaterCalculator.formatTotalVolume(3000, WeightUnit.KG))
        assertEquals("8 oz", WaterCalculator.formatCupSize(237, WeightUnit.LBS))
        assertEquals("64 fl oz", WaterCalculator.formatTotalVolume(1893, WeightUnit.LBS))

        val backToMl = WaterCalculator.fluidOzToMl(WaterCalculator.mlToFluidOz(500))
        assertTrue(kotlin.math.abs(500 - backToMl) <= 1)
    }

    @Test
    fun `nextReminderTriggerMillis stays inside daytime window and rolls to tomorrow after endHour`() {
        val zone = ZoneId.of("UTC")

        // Before startHour (06:30) -> schedules today at 08:00
        val earlyMorning = ZonedDateTime.of(2026, 12, 2, 6, 30, 0, 0, zone)
        val expectedMorning = ZonedDateTime.of(2026, 12, 2, 8, 0, 0, 0, zone).toInstant().toEpochMilli()
        assertEquals(
            expectedMorning,
            WaterCalculator.nextReminderTriggerMillis(earlyMorning.toInstant().toEpochMilli(), 8, 22, 120, zone)
        )

        // Mid-day (10:15) with 120-min interval from 08:00 -> next slot is 12:00
        val midDay = ZonedDateTime.of(2026, 12, 2, 10, 15, 0, 0, zone)
        val expectedNoon = ZonedDateTime.of(2026, 12, 2, 12, 0, 0, 0, zone).toInstant().toEpochMilli()
        assertEquals(
            expectedNoon,
            WaterCalculator.nextReminderTriggerMillis(midDay.toInstant().toEpochMilli(), 8, 22, 120, zone)
        )

        // Late evening after endHour (22:10) -> schedules tomorrow at 08:00
        val lateNight = ZonedDateTime.of(2026, 12, 2, 22, 10, 0, 0, zone)
        val expectedTomorrow = ZonedDateTime.of(2026, 12, 3, 8, 0, 0, 0, zone).toInstant().toEpochMilli()
        assertEquals(
            expectedTomorrow,
            WaterCalculator.nextReminderTriggerMillis(lateNight.toInstant().toEpochMilli(), 8, 22, 120, zone)
        )
    }

    @Test
    fun `parseValidatedDrinkAmountMl enforces 50-5000 ml across metric and imperial`() {
        assertNull(WaterCalculator.parseValidatedDrinkAmountMl("", WeightUnit.KG))
        assertNull(WaterCalculator.parseValidatedDrinkAmountMl("10", WeightUnit.KG))
        assertNull(WaterCalculator.parseValidatedDrinkAmountMl("5001", WeightUnit.KG))
        assertEquals(50, WaterCalculator.parseValidatedDrinkAmountMl("50", WeightUnit.KG))
        assertEquals(5000, WaterCalculator.parseValidatedDrinkAmountMl("5000", WeightUnit.KG))

        assertNull(WaterCalculator.parseValidatedDrinkAmountMl("1", WeightUnit.LBS))
        assertEquals(59, WaterCalculator.parseValidatedDrinkAmountMl("2", WeightUnit.LBS))
        assertEquals(4998, WaterCalculator.parseValidatedDrinkAmountMl("169", WeightUnit.LBS))
        assertNull(WaterCalculator.parseValidatedDrinkAmountMl("170", WeightUnit.LBS))

        assertEquals("50–5,000 ml", WaterCalculator.formatAllowedDrinkRange(WeightUnit.KG))
        assertEquals("2–169 fl oz", WaterCalculator.formatAllowedDrinkRange(WeightUnit.LBS))
    }
}
