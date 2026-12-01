package com.ascend.workout.domain.util

import com.ascend.workout.data.local.entity.WorkoutSetEntity
import com.ascend.workout.domain.model.Equipment
import com.ascend.workout.domain.model.ExerciseTrackingType
import com.ascend.workout.domain.model.SetType

data class PrEvaluationResult(
    val is1RmOrPeakPr: Boolean,
    val isRepPr: Boolean,
    val isVolumePr: Boolean
) {
    val anyPr: Boolean get() = is1RmOrPeakPr || isRepPr || isVolumePr
}

/**
 * Computes which [WorkoutSetEntity] rows should have `isPr`, `isRepPr`, and `isVolumePr` flags
 * given chronological sets for one exercise across sessions.
 */
object PrRecalculator {

    fun computeUpdatedPrSets(
        chronologicalSets: List<WorkoutSetEntity>,
        equipment: Equipment,
        latestBodyWeightKg: Double?,
        trackingType: ExerciseTrackingType = ExerciseTrackingType.WEIGHT_REPS
    ): List<WorkoutSetEntity> {
        if (chronologicalSets.isEmpty()) return emptyList()

        val updates = mutableListOf<WorkoutSetEntity>()
        val priorCompletedSets = mutableListOf<WorkoutSetEntity>()

        // Group preserves insertion order (sessions are already sorted chronologically by startedAt ASC)
        val bySession = LinkedHashMap<Long, MutableList<WorkoutSetEntity>>()
        chronologicalSets.forEach { set ->
            bySession.getOrPut(set.sessionId) { mutableListOf() }.add(set)
        }

        for ((_, sessionSets) in bySession) {
            val completedInSession = mutableListOf<WorkoutSetEntity>()
            for (set in sessionSets) {
                val result = evaluateAgainstHistory(
                    candidate = set,
                    priorWorkingSets = priorCompletedSets,
                    equipment = equipment,
                    latestBodyWeightKg = latestBodyWeightKg,
                    trackingType = trackingType
                )
                if (set.isPr != result.is1RmOrPeakPr ||
                    set.isRepPr != result.isRepPr ||
                    set.isVolumePr != result.isVolumePr
                ) {
                    updates.add(
                        set.copy(
                            isPr = result.is1RmOrPeakPr,
                            isRepPr = result.isRepPr,
                            isVolumePr = result.isVolumePr
                        )
                    )
                }
                if (set.isCompleted && isEligibleWorkingSet(set)) {
                    completedInSession.add(set)
                }
            }
            priorCompletedSets.addAll(completedInSession)
        }
        return updates
    }

    fun evaluateAgainstHistory(
        candidate: WorkoutSetEntity,
        priorWorkingSets: List<WorkoutSetEntity>,
        equipment: Equipment,
        latestBodyWeightKg: Double?,
        trackingType: ExerciseTrackingType = ExerciseTrackingType.WEIGHT_REPS
    ): PrEvaluationResult {
        if (!candidate.isCompleted || !isEligibleWorkingSet(candidate) || priorWorkingSets.isEmpty()) {
            return PrEvaluationResult(is1RmOrPeakPr = false, isRepPr = false, isVolumePr = false)
        }

        return when (trackingType) {
            ExerciseTrackingType.TIMED -> {
                val duration = candidate.durationSeconds ?: 0
                val bestPriorDuration = priorWorkingSets.maxOfOrNull { it.durationSeconds ?: 0 } ?: 0
                val durationPr = duration > 0 && bestPriorDuration > 0 && duration > bestPriorDuration
                PrEvaluationResult(is1RmOrPeakPr = durationPr, isRepPr = false, isVolumePr = false)
            }
            ExerciseTrackingType.CARDIO -> {
                val distance = candidate.distanceMeters ?: 0.0
                val bestPriorDist = priorWorkingSets.maxOfOrNull { it.distanceMeters ?: 0.0 } ?: 0.0
                val distancePr = distance > 0.0 && bestPriorDist > 0.0 && distance > bestPriorDist + 1.0
                PrEvaluationResult(is1RmOrPeakPr = distancePr, isRepPr = false, isVolumePr = false)
            }
            ExerciseTrackingType.WEIGHT_REPS -> {
                val effectiveLoad = WorkoutMath.effectiveLoadKg(
                    loggedWeightKg = candidate.weightKg,
                    equipment = equipment,
                    latestBodyWeightKg = latestBodyWeightKg
                )
                if (effectiveLoad <= 0.0 || candidate.reps <= 0) {
                    return PrEvaluationResult(is1RmOrPeakPr = false, isRepPr = false, isVolumePr = false)
                }

                val current1Rm = WorkoutMath.estimatedOneRepMaxKg(effectiveLoad, candidate.reps, candidate.rpe)
                val currentSetVol = effectiveLoad * candidate.reps

                var bestPrior1Rm = 0.0
                var bestPriorVol = 0.0
                var bestPriorRepsAtOrAboveLoad: Int? = null

                for (prev in priorWorkingSets) {
                    if (!prev.isCompleted || !isEligibleWorkingSet(prev) || prev.reps <= 0) continue
                    val prevLoad = WorkoutMath.effectiveLoadKg(prev.weightKg, equipment, latestBodyWeightKg)
                    if (prevLoad <= 0.0) continue

                    val prev1Rm = WorkoutMath.estimatedOneRepMaxKg(prevLoad, prev.reps, prev.rpe)
                    if (prev1Rm > bestPrior1Rm) bestPrior1Rm = prev1Rm

                    val prevVol = prevLoad * prev.reps
                    if (prevVol > bestPriorVol) bestPriorVol = prevVol

                    if (prevLoad >= effectiveLoad - 0.5) {
                        val currentMax = bestPriorRepsAtOrAboveLoad ?: 0
                        if (prev.reps > currentMax) {
                            bestPriorRepsAtOrAboveLoad = prev.reps
                        }
                    }
                }

                val is1RmPr = bestPrior1Rm > 0.0 && current1Rm > bestPrior1Rm + 0.01
                val isRepPr = bestPriorRepsAtOrAboveLoad != null && candidate.reps > bestPriorRepsAtOrAboveLoad
                val isVolumePr = bestPriorVol > 0.0 && currentSetVol > bestPriorVol + 0.5

                PrEvaluationResult(
                    is1RmOrPeakPr = is1RmPr,
                    isRepPr = isRepPr,
                    isVolumePr = isVolumePr
                )
            }
        }
    }

    private fun isEligibleWorkingSet(set: WorkoutSetEntity): Boolean =
        !set.isWarmup && set.setType != SetType.WARMUP
}
