package com.ascend.workout.domain.overload

import com.ascend.workout.data.local.entity.ExerciseEntity
import com.ascend.workout.data.local.entity.WorkoutSetEntity
import com.ascend.workout.domain.model.Equipment
import com.ascend.workout.domain.model.ExerciseTrackingType
import com.ascend.workout.domain.model.SetType
import com.ascend.workout.domain.model.WeightUnit
import com.ascend.workout.domain.util.WorkoutMath
import java.util.Locale
import kotlin.math.roundToInt

enum class OverloadAction {
    INCREASE_WEIGHT,
    INCREASE_REPS,
    HOLD_CONSOLIDATE
}

data class OverloadSuggestion(
    val exerciseId: Long,
    val suggestedWeightKg: Double,
    val suggestedReps: Int,
    val action: OverloadAction,
    val rationale: String
)

object OverloadAdvisor {

    fun suggest(
        exercise: ExerciseEntity,
        previousWorkingSets: List<WorkoutSetEntity>,
        targetRepMin: Int = 8,
        targetRepMax: Int = 12,
        unit: WeightUnit = WeightUnit.KG,
        deloadMode: Boolean = false
    ): OverloadSuggestion? {
        if (exercise.trackingType != ExerciseTrackingType.WEIGHT_REPS) return null

        val workingSets = previousWorkingSets.filter {
            !it.isWarmup && it.setType != SetType.WARMUP && it.isCompleted && it.reps > 0
        }
        if (workingSets.isEmpty()) return null

        val safeMin = targetRepMin.coerceIn(1, 100)
        val safeMax = targetRepMax.coerceAtLeast(safeMin).coerceIn(1, 100)

        // Treat drop sets separately when computing primary top-set progression if normal working sets exist
        val primarySets = workingSets.filter { it.setType == SetType.WORKING }.ifEmpty { workingSets }
        val topSet = primarySets.maxWithOrNull(
            compareBy<WorkoutSetEntity> { it.weightKg }.thenBy { it.reps }
        ) ?: return null

        if (deloadMode) {
            val stepDisplay = incrementStepDisplay(exercise.equipment, unit)
            val deloadKg = if (topSet.weightKg > 0.0 && exercise.equipment != Equipment.BODYWEIGHT) {
                val targetDisplay = roundToStep(WorkoutMath.toDisplayWeight(topSet.weightKg * 0.75, unit), stepDisplay)
                WorkoutMath.toCanonicalKg(targetDisplay.coerceAtLeast(stepDisplay), unit)
            } else {
                topSet.weightKg
            }
            val deloadReps = (topSet.reps * 0.7).roundToInt().coerceAtLeast(1)
            val summary = if (deloadKg > 0.0) {
                "Deload week: ~75% load (${WorkoutMath.formatWeight(deloadKg, unit)} × $deloadReps) for recovery"
            } else {
                "Deload week: stop well short of failure (~$deloadReps reps)"
            }
            return OverloadSuggestion(
                exerciseId = exercise.id,
                suggestedWeightKg = deloadKg,
                suggestedReps = deloadReps,
                action = OverloadAction.HOLD_CONSOLIDATE,
                rationale = summary
            )
        }

        val minRepsAtTopWeight = primarySets
            .filter { kotlin.math.abs(it.weightKg - topSet.weightKg) <= 0.5 }
            .minOfOrNull { it.reps } ?: topSet.reps

        val rpeValues = primarySets.mapNotNull { it.rpe }
        val avgRpe = if (rpeValues.isNotEmpty()) rpeValues.average().toFloat() else null

        if (topSet.weightKg <= 0.0 || exercise.equipment == Equipment.BODYWEIGHT) {
            if (avgRpe != null && avgRpe >= 9.5f && topSet.reps < safeMax) {
                return OverloadSuggestion(
                    exerciseId = exercise.id,
                    suggestedWeightKg = topSet.weightKg,
                    suggestedReps = topSet.reps,
                    action = OverloadAction.HOLD_CONSOLIDATE,
                    rationale = "High RPE (${formatRpe(avgRpe)}) last session — match ${topSet.reps} reps cleanly"
                )
            }
            val nextReps = (minRepsAtTopWeight + 1).coerceAtLeast(safeMin)
            return OverloadSuggestion(
                exerciseId = exercise.id,
                suggestedWeightKg = topSet.weightKg,
                suggestedReps = nextReps,
                action = OverloadAction.INCREASE_REPS,
                rationale = "Add +1 rep from last session ($minRepsAtTopWeight -> $nextReps reps)"
            )
        }

        if (avgRpe != null && avgRpe >= 9.5f && minRepsAtTopWeight < safeMax) {
            return OverloadSuggestion(
                exerciseId = exercise.id,
                suggestedWeightKg = topSet.weightKg,
                suggestedReps = topSet.reps,
                action = OverloadAction.HOLD_CONSOLIDATE,
                rationale = "Peak RPE (${formatRpe(avgRpe)}) last session — repeat weight before progressing"
            )
        }

        val readyToAddWeight = minRepsAtTopWeight >= safeMax && (avgRpe == null || avgRpe <= 8.5f)
        if (readyToAddWeight) {
            val stepDisplay = incrementStepDisplay(exercise.equipment, unit)
            val currentDisplay = WorkoutMath.toDisplayWeight(topSet.weightKg, unit)
            val targetDisplay = roundToStep(currentDisplay + stepDisplay, stepDisplay)
            val targetKg = WorkoutMath.toCanonicalKg(targetDisplay, unit)
            val resetReps = safeMin
            return OverloadSuggestion(
                exerciseId = exercise.id,
                suggestedWeightKg = targetKg,
                suggestedReps = resetReps,
                action = OverloadAction.INCREASE_WEIGHT,
                rationale = "Hit $safeMax-rep cap cleanly — increase to ${WorkoutMath.formatWeight(targetKg, unit)} x $resetReps"
            )
        }

        if (minRepsAtTopWeight < safeMax) {
            val nextReps = (minRepsAtTopWeight + 1).coerceAtMost(safeMax)
            return OverloadSuggestion(
                exerciseId = exercise.id,
                suggestedWeightKg = topSet.weightKg,
                suggestedReps = nextReps,
                action = OverloadAction.INCREASE_REPS,
                rationale = "Double progression: aim for $nextReps reps (target $safeMin-$safeMax) at ${WorkoutMath.formatWeight(topSet.weightKg, unit)}"
            )
        }

        return OverloadSuggestion(
            exerciseId = exercise.id,
            suggestedWeightKg = topSet.weightKg,
            suggestedReps = safeMax,
            action = OverloadAction.HOLD_CONSOLIDATE,
            rationale = "RPE was ${avgRpe?.let { formatRpe(it) } ?: "high"} — solidify $safeMax reps at ${WorkoutMath.formatWeight(topSet.weightKg, unit)}"
        )
    }

    private fun incrementStepDisplay(equipment: Equipment, unit: WeightUnit): Double = when (unit) {
        WeightUnit.KG -> when (equipment) {
            Equipment.BARBELL, Equipment.MACHINE, Equipment.CABLE -> 2.5
            Equipment.DUMBBELL, Equipment.KETTLEBELL -> 2.0
            Equipment.BODYWEIGHT, Equipment.BAND, Equipment.OTHER -> 1.25
        }
        WeightUnit.LBS -> when (equipment) {
            Equipment.BARBELL, Equipment.MACHINE, Equipment.CABLE, Equipment.DUMBBELL, Equipment.KETTLEBELL -> 5.0
            Equipment.BODYWEIGHT, Equipment.BAND, Equipment.OTHER -> 2.5
        }
    }

    private fun roundToStep(value: Double, step: Double): Double {
        if (step <= 0.0) return value
        return (value / step).roundToInt() * step
    }

    private fun formatRpe(rpe: Float): String {
        return if (rpe % 1f == 0f) rpe.toInt().toString() else String.format(Locale.US, "%.1f", rpe)
    }
}
