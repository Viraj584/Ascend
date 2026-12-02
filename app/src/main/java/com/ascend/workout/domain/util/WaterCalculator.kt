package com.ascend.workout.domain.util

import com.ascend.workout.domain.model.WeightUnit
import java.time.Instant
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt

/**
 * Pure domain calculations for recommended daily water intake, metric/imperial fluid formatting,
 * and daytime-bounded hydration reminder scheduling.
 */
object WaterCalculator {
    const val MIN_LOG_AMOUNT_ML = 50
    const val MAX_LOG_AMOUNT_ML = 5000
    private const val ML_PER_FLUID_OZ = 29.5735295625
    private const val MIN_GOAL_ML = 1500
    private const val MAX_GOAL_ML = 6000
    private const val DEFAULT_WEIGHT_KG = 75.0

    /**
     * Computes a practical daily hydration target in canonical milliliters (ml), snapped to 50 ml.
     */
    fun calculateDailyGoalMl(
        weightKg: Double?,
        workoutMinutes: Int = 60,
        workoutDaysPerWeek: Int = 4,
        isTrainingDay: Boolean = true,
        warmClimate: Boolean = false
    ): Int {
        val effectiveWeight = weightKg?.takeIf { it > 0.0 } ?: DEFAULT_WEIGHT_KG
        val baseMl = effectiveWeight * 33.0
        val trainingAddonMl = if (isTrainingDay) {
            (workoutMinutes.coerceIn(0, 240) / 30.0) * 300.0
        } else {
            0.0
        }
        val weeklyBaselineMl = workoutDaysPerWeek.coerceIn(1, 7) * 50.0
        val climateAddonMl = if (warmClimate) 400.0 else 0.0
        val raw = baseMl + trainingAddonMl + weeklyBaselineMl + climateAddonMl
        val snapped = ((raw / 50.0).roundToInt() * 50)
        return snapped.coerceIn(MIN_GOAL_ML, MAX_GOAL_ML)
    }

    fun mlToFluidOz(ml: Int): Double = ml.coerceAtLeast(0) / ML_PER_FLUID_OZ

    fun fluidOzToMl(oz: Double): Int = (oz.coerceAtLeast(0.0) * ML_PER_FLUID_OZ).roundToInt()

    /**
     * Converts a user-entered drink amount in the active display unit to canonical milliliters,
     * returning `null` if blank, unparseable, or outside [MIN_LOG_AMOUNT_ML]..[MAX_LOG_AMOUNT_ML].
     */
    fun parseValidatedDrinkAmountMl(rawInput: String, unit: WeightUnit): Int? {
        val rawValue = rawInput.trim().toDoubleOrNull() ?: return null
        if (rawValue.isNaN() || rawValue.isInfinite()) return null
        val ml = when (unit) {
            WeightUnit.KG -> rawValue.roundToInt()
            WeightUnit.LBS -> fluidOzToMl(rawValue)
        }
        return ml.takeIf { it in MIN_LOG_AMOUNT_ML..MAX_LOG_AMOUNT_ML }
    }

    fun formatAllowedDrinkRange(unit: WeightUnit): String {
        val formatter = NumberFormat.getIntegerInstance(Locale.US)
        return when (unit) {
            WeightUnit.KG -> "${formatter.format(MIN_LOG_AMOUNT_ML)}–${formatter.format(MAX_LOG_AMOUNT_ML)} ml"
            WeightUnit.LBS -> {
                val minOz = ceil(mlToFluidOz(MIN_LOG_AMOUNT_ML)).toInt()
                val maxOz = floor(mlToFluidOz(MAX_LOG_AMOUNT_ML)).toInt()
                "${formatter.format(minOz)}–${formatter.format(maxOz)} fl oz"
            }
        }
    }

    fun defaultQuickCupOptionsMl(unit: WeightUnit): List<Int> = when (unit) {
        WeightUnit.KG -> listOf(250, 500, 750)
        // 8 fl oz (~237 ml), 16 fl oz (~473 ml), 24 fl oz (~710 ml)
        WeightUnit.LBS -> listOf(237, 473, 710)
    }

    fun formatCupSize(ml: Int, unit: WeightUnit): String = when (unit) {
        WeightUnit.KG -> "${ml.coerceAtLeast(0)} ml"
        WeightUnit.LBS -> "${mlToFluidOz(ml).roundToInt()} oz"
    }

    fun formatTotalVolume(ml: Int, unit: WeightUnit): String {
        val safeMl = ml.coerceAtLeast(0)
        return when (unit) {
            WeightUnit.KG -> if (safeMl >= 1000) {
                val liters = safeMl / 1000.0
                String.format(Locale.US, "%.2f L", liters).replace(".00 L", ".0 L")
            } else {
                "$safeMl ml"
            }
            WeightUnit.LBS -> "${mlToFluidOz(safeMl).roundToInt()} fl oz"
        }
    }

    /**
     * Returns the next reminder timestamp (epoch millis) strictly after [nowMillis] inside the
     * configured `[startHour:00, endHour:00]` active window, stepping every [intervalMinutes].
     */
    fun nextReminderTriggerMillis(
        nowMillis: Long,
        startHour: Int,
        endHour: Int,
        intervalMinutes: Int,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Long {
        val safeStart = startHour.coerceIn(0, 22)
        val safeEnd = endHour.coerceIn(safeStart + 1, 23)
        val safeInterval = intervalMinutes.coerceIn(30, 360)

        val nowZdt = Instant.ofEpochMilli(nowMillis).atZone(zoneId)
        val today = nowZdt.toLocalDate()
        val windowStartToday = LocalDateTime.of(today, LocalTime.of(safeStart, 0))
        val windowEndToday = LocalDateTime.of(today, LocalTime.of(safeEnd, 0))

        var candidate = windowStartToday
        while (!candidate.isAfter(windowEndToday)) {
            val candidateMillis = candidate.atZone(zoneId).toInstant().toEpochMilli()
            if (candidateMillis > nowMillis) {
                return candidateMillis
            }
            candidate = candidate.plusMinutes(safeInterval.toLong())
        }

        // Next day at window start
        return LocalDateTime.of(today.plusDays(1), LocalTime.of(safeStart, 0))
            .atZone(zoneId)
            .toInstant()
            .toEpochMilli()
    }
}
