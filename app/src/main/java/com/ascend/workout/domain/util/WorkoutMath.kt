package com.ascend.workout.domain.util

import com.ascend.workout.domain.model.BiologicalSex
import com.ascend.workout.domain.model.Equipment
import com.ascend.workout.domain.model.WeightUnit
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

object WorkoutMath {
    private const val LBS_PER_KG = 2.20462262185
    private const val CM_PER_INCH = 2.54
    private const val METERS_PER_MILE = 1609.344
    private const val MAX_EPLEY_REPS = 15

    fun kgToLbs(kg: Double): Double = kg * LBS_PER_KG

    fun lbsToKg(lbs: Double): Double = lbs / LBS_PER_KG

    fun toDisplayWeight(kg: Double, unit: WeightUnit): Double = when (unit) {
        WeightUnit.KG -> kg
        WeightUnit.LBS -> kgToLbs(kg)
    }

    fun toCanonicalKg(displayValue: Double, unit: WeightUnit): Double = when (unit) {
        WeightUnit.KG -> displayValue
        WeightUnit.LBS -> lbsToKg(displayValue)
    }

    fun snapDisplayWeight(displayValue: Double, unit: WeightUnit): Double {
        if (displayValue <= 0.0) return 0.0
        val step = when (unit) {
            WeightUnit.KG -> 0.25
            WeightUnit.LBS -> 0.5
        }
        val nearestStep = (displayValue / step).roundToInt() * step
        return if (abs(displayValue - nearestStep) <= step * 0.3) {
            nearestStep
        } else {
            (displayValue * 10.0).roundToInt() / 10.0
        }
    }

    fun formatWeightNumber(kg: Double, unit: WeightUnit): String {
        val snapped = snapDisplayWeight(toDisplayWeight(kg, unit), unit)
        return when {
            snapped % 1.0 == 0.0 -> snapped.toInt().toString()
            (snapped * 10.0) % 1.0 == 0.0 -> String.format(Locale.US, "%.1f", snapped)
            else -> String.format(Locale.US, "%.2f", snapped).trimEnd('0').trimEnd('.')
        }
    }

    fun formatWeight(kg: Double, unit: WeightUnit): String =
        "${formatWeightNumber(kg, unit)} ${unit.label}"

    fun effectiveLoadKg(
        loggedWeightKg: Double,
        equipment: Equipment,
        latestBodyWeightKg: Double?
    ): Double {
        val added = loggedWeightKg.coerceAtLeast(0.0)
        return if (equipment == Equipment.BODYWEIGHT) {
            (latestBodyWeightKg?.takeIf { it > 0.0 } ?: 0.0) + added
        } else {
            added
        }
    }

    fun cmToInches(cm: Double): Double = cm / CM_PER_INCH

    fun inchesToCm(inches: Double): Double = inches * CM_PER_INCH

    fun toDisplayLength(cm: Double, unit: WeightUnit): Double = when (unit) {
        WeightUnit.KG -> cm
        WeightUnit.LBS -> cmToInches(cm)
    }

    fun toCanonicalCm(displayValue: Double, unit: WeightUnit): Double = when (unit) {
        WeightUnit.KG -> displayValue
        WeightUnit.LBS -> inchesToCm(displayValue)
    }

    fun formatLength(cm: Double, unit: WeightUnit): String {
        val value = toDisplayLength(cm, unit)
        val rounded = (value * 10.0).roundToInt() / 10.0
        return "${String.format(Locale.US, "%.1f", rounded)} ${unit.lengthLabel}"
    }

    /**
     * Epley estimated 1RM formula in kg, capped for high-rep sets and optionally adjusted for RPE/RIR.
     */
    @JvmOverloads
    fun estimatedOneRepMaxKg(weightKg: Double, reps: Int, rpe: Float? = null): Double {
        if (weightKg <= 0.0 || reps <= 0) return 0.0
        val rir = rpe?.let { (10.0 - it.toDouble()).coerceIn(0.0, 5.0) } ?: 0.0
        if (reps == 1 && rir == 0.0) return weightKg
        val effectiveReps = (reps + rir).coerceAtMost(MAX_EPLEY_REPS.toDouble())
        return weightKg * (1.0 + effectiveReps / 30.0)
    }

    fun distanceUnitLabel(unit: WeightUnit): String = when (unit) {
        WeightUnit.KG -> "km"
        WeightUnit.LBS -> "mi"
    }

    fun toDisplayDistance(meters: Double, unit: WeightUnit): Double = when (unit) {
        WeightUnit.KG -> meters.coerceAtLeast(0.0) / 1000.0
        WeightUnit.LBS -> meters.coerceAtLeast(0.0) / METERS_PER_MILE
    }

    fun toCanonicalMeters(displayValue: Double, unit: WeightUnit): Double = when (unit) {
        WeightUnit.KG -> displayValue.coerceAtLeast(0.0) * 1000.0
        WeightUnit.LBS -> displayValue.coerceAtLeast(0.0) * METERS_PER_MILE
    }

    fun formatDistanceNumber(meters: Double, unit: WeightUnit): String {
        val value = (toDisplayDistance(meters, unit) * 100.0).roundToInt() / 100.0
        return when {
            value <= 0.0 -> "0"
            value % 1.0 == 0.0 -> value.toInt().toString()
            else -> String.format(Locale.US, "%.2f", value).trimEnd('0').trimEnd('.')
        }
    }

    fun formatDistance(meters: Double, unit: WeightUnit): String =
        "${formatDistanceNumber(meters, unit)} ${distanceUnitLabel(unit)}"

    fun formatDurationSeconds(totalSeconds: Long): String {
        val clamped = totalSeconds.coerceAtLeast(0L)
        val hours = clamped / 3600
        val minutes = (clamped % 3600) / 60
        val seconds = clamped % 60
        return if (hours > 0) {
            String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%02d:%02d", minutes, seconds)
        }
    }

    fun feetInchesToCm(feet: Int, inches: Double): Double {
        val totalInches = (feet.coerceAtLeast(0) * 12.0) + inches.coerceAtLeast(0.0)
        return inchesToCm(totalInches)
    }

    fun cmToFeetAndInches(cm: Double): Pair<Int, Int> {
        val totalInches = cmToInches(cm.coerceAtLeast(0.0)).roundToInt()
        val feet = totalInches / 12
        val inches = totalInches % 12
        return feet to inches
    }

    fun formatHeight(cm: Double, unit: WeightUnit): String = when (unit) {
        WeightUnit.KG -> "${cm.roundToInt()} cm"
        WeightUnit.LBS -> {
            val (ft, inc) = cmToFeetAndInches(cm)
            "${ft}ft ${inc}in"
        }
    }

    fun calculateBmi(weightKg: Double?, heightCm: Double?): Double? {
        if (weightKg == null || heightCm == null || weightKg <= 0.0 || heightCm <= 0.0) return null
        val meters = heightCm / 100.0
        return weightKg / (meters * meters)
    }

    fun bmiCategory(bmi: Double): String = when {
        bmi < 18.5 -> "Underweight"
        bmi < 25.0 -> "Normal"
        bmi < 30.0 -> "Overweight"
        else -> "Obese"
    }

    /**
     * Mifflin-St Jeor resting BMR estimate in kcal/day.
     */
    fun estimatedBmrKcal(
        weightKg: Double?,
        heightCm: Double?,
        age: Int?,
        sex: BiologicalSex
    ): Int? {
        if (weightKg == null || heightCm == null || age == null) return null
        if (weightKg <= 0.0 || heightCm <= 0.0 || age <= 0) return null
        val sexOffset = when (sex) {
            BiologicalSex.MALE -> 5.0
            BiologicalSex.FEMALE -> -161.0
            BiologicalSex.OTHER, BiologicalSex.UNSPECIFIED -> -78.0
        }
        return (10.0 * weightKg + 6.25 * heightCm - 5.0 * age + sexOffset).roundToInt()
    }
}
