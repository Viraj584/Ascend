package com.ascend.workout.domain.util

import com.ascend.workout.data.local.entity.WorkoutSetEntity
import com.ascend.workout.domain.model.Equipment
import com.ascend.workout.domain.model.SetType

/**
 * Computes which [WorkoutSetEntity] rows should have `isPr = true` given chronological sets for one exercise.
 */
object PrRecalculator {
    fun computeUpdatedPrSets(
        chronologicalSets: List<WorkoutSetEntity>,
        equipment: Equipment,
        latestBodyWeightKg: Double?
    ): List<WorkoutSetEntity> {
        if (chronologicalSets.isEmpty()) return emptyList()

        val updates = mutableListOf<WorkoutSetEntity>()
        var runningBestPrior1Rm = 0.0

        // Group preserves insertion order (sessions are already sorted chronologically by startedAt ASC)
        val bySession = LinkedHashMap<Long, MutableList<WorkoutSetEntity>>()
        chronologicalSets.forEach { set ->
            bySession.getOrPut(set.sessionId) { mutableListOf() }.add(set)
        }

        for ((_, sessionSets) in bySession) {
            var sessionBest1Rm = 0.0
            for (set in sessionSets) {
                val isWorking = !set.isWarmup && set.setType != SetType.WARMUP
                val effectiveLoad = WorkoutMath.effectiveLoadKg(
                    loggedWeightKg = set.weightKg,
                    equipment = equipment,
                    latestBodyWeightKg = latestBodyWeightKg
                )
                val oneRm = if (set.isCompleted && isWorking && set.reps > 0 && effectiveLoad > 0.0) {
                    WorkoutMath.estimatedOneRepMaxKg(effectiveLoad, set.reps, set.rpe)
                } else {
                    0.0
                }
                val shouldBePr = runningBestPrior1Rm > 0.0 && oneRm > runningBestPrior1Rm + 0.01
                if (set.isPr != shouldBePr) {
                    updates.add(set.copy(isPr = shouldBePr))
                }
                if (oneRm > sessionBest1Rm) {
                    sessionBest1Rm = oneRm
                }
            }
            if (sessionBest1Rm > runningBestPrior1Rm) {
                runningBestPrior1Rm = sessionBest1Rm
            }
        }
        return updates
    }
}
