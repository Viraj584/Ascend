package com.ascend.workout.domain.util

import com.ascend.workout.domain.model.WeightUnit
import kotlin.math.roundToInt

data class WarmupSetPlan(
    val weightKg: Double,
    val reps: Int,
    val percentOfWorking: Int,
    val label: String
)

object WarmupGenerator {

    fun generate(
        workingWeightKg: Double,
        unit: WeightUnit,
        barWeightDisplay: Double = PlateCalculator.defaultBarWeight(unit)
    ): List<WarmupSetPlan> {
        val workingDisplay = WorkoutMath.toDisplayWeight(workingWeightKg, unit)
        val safeBar = barWeightDisplay.coerceAtLeast(0.0)
        if (workingDisplay <= 0.0) return emptyList()

        if (workingDisplay <= safeBar * 1.15) {
            val barKg = WorkoutMath.toCanonicalKg(safeBar.coerceAtMost(workingDisplay), unit)
            return listOf(
                WarmupSetPlan(
                    weightKg = barKg,
                    reps = 8,
                    percentOfWorking = 100,
                    label = "Movement prep"
                )
            )
        }

        val steps = buildList {
            add(Triple(safeBar, 10, "Empty bar"))
            val fiftyFive = PlateCalculator.calculate(
                targetDisplayWeight = workingDisplay * 0.55,
                unit = unit,
                barWeight = safeBar
            ).achievableWeight
            if (fiftyFive > safeBar + 1.0 && fiftyFive < workingDisplay - 1.0) {
                add(Triple(fiftyFive, 5, "55% ramp"))
            }

            val seventyFive = PlateCalculator.calculate(
                targetDisplayWeight = workingDisplay * 0.75,
                unit = unit,
                barWeight = safeBar
            ).achievableWeight
            if (seventyFive > fiftyFive + 1.0 && seventyFive < workingDisplay - 1.0) {
                add(Triple(seventyFive, 3, "75% ramp"))
            }

            if (workingDisplay >= safeBar * 2.0) {
                val eightyEight = PlateCalculator.calculate(
                    targetDisplayWeight = workingDisplay * 0.88,
                    unit = unit,
                    barWeight = safeBar
                ).achievableWeight
                if (eightyEight > seventyFive + 1.0 && eightyEight < workingDisplay - 1.0) {
                    add(Triple(eightyEight, 1, "88% primer"))
                }
            }
        }

        return steps.map { (displayWeight, reps, label) ->
            val pct = ((displayWeight / workingDisplay) * 100.0).roundToInt().coerceIn(1, 100)
            WarmupSetPlan(
                weightKg = WorkoutMath.toCanonicalKg(displayWeight, unit),
                reps = reps,
                percentOfWorking = pct,
                label = label
            )
        }
    }
}
