package com.ascend.workout.domain.util

import com.ascend.workout.domain.model.WeightUnit
import java.util.Locale
import kotlin.math.abs

data class PlateCount(
    val weight: Double,
    val count: Int
)

data class PlateLoadBreakdown(
    val targetWeight: Double,
    val achievableWeight: Double,
    val barWeight: Double,
    val platesPerSide: List<PlateCount>,
    val remainderPerSide: Double,
    val unit: WeightUnit
) {
    val isExact: Boolean get() = abs(remainderPerSide) < 0.01 && targetWeight >= barWeight

    fun summaryPerSide(): String {
        if (targetWeight <= barWeight) return "Empty bar (${formatPlateValue(barWeight)} ${unit.label})"
        if (platesPerSide.isEmpty()) return "Empty bar"
        return platesPerSide.joinToString(" + ") { "${it.count}x${formatPlateValue(it.weight)}" } + " per side"
    }

    companion object {
        fun formatPlateValue(value: Double): String {
            return if (value % 1.0 == 0.0) {
                value.toInt().toString()
            } else if ((value * 10.0) % 1.0 == 0.0) {
                String.format(Locale.US, "%.1f", value)
            } else {
                String.format(Locale.US, "%.2f", value)
            }
        }
    }
}

object PlateCalculator {
    val DEFAULT_KG_PLATES = listOf(25.0, 20.0, 15.0, 10.0, 5.0, 2.5, 1.25)
    val DEFAULT_LBS_PLATES = listOf(45.0, 35.0, 25.0, 10.0, 5.0, 2.5)

    fun defaultBarWeight(unit: WeightUnit): Double = when (unit) {
        WeightUnit.KG -> 20.0
        WeightUnit.LBS -> 45.0
    }

    fun barPresets(unit: WeightUnit): List<Double> = when (unit) {
        WeightUnit.KG -> listOf(20.0, 15.0, 10.0)
        WeightUnit.LBS -> listOf(45.0, 35.0, 25.0)
    }

    fun defaultPlates(unit: WeightUnit): List<Double> = when (unit) {
        WeightUnit.KG -> DEFAULT_KG_PLATES
        WeightUnit.LBS -> DEFAULT_LBS_PLATES
    }

    fun calculate(
        targetDisplayWeight: Double,
        unit: WeightUnit,
        barWeight: Double = defaultBarWeight(unit),
        availablePlates: List<Double> = defaultPlates(unit)
    ): PlateLoadBreakdown {
        val safeBar = barWeight.coerceAtLeast(0.0)
        val safeTarget = targetDisplayWeight.coerceAtLeast(0.0)
        if (safeTarget <= safeBar) {
            return PlateLoadBreakdown(
                targetWeight = safeTarget,
                achievableWeight = safeBar,
                barWeight = safeBar,
                platesPerSide = emptyList(),
                remainderPerSide = 0.0,
                unit = unit
            )
        }

        val sortedPlates = availablePlates.filter { it > 0.0 }.sortedDescending()
        var remainingPerSide = (safeTarget - safeBar) / 2.0
        val counts = mutableListOf<PlateCount>()
        var loadedPerSide = 0.0

        for (plate in sortedPlates) {
            val count = ((remainingPerSide + 1e-4) / plate).toInt()
            if (count > 0) {
                counts.add(PlateCount(plate, count))
                val added = plate * count
                loadedPerSide += added
                remainingPerSide = (remainingPerSide - added).coerceAtLeast(0.0)
            }
        }

        return PlateLoadBreakdown(
            targetWeight = safeTarget,
            achievableWeight = safeBar + loadedPerSide * 2.0,
            barWeight = safeBar,
            platesPerSide = counts,
            remainderPerSide = remainingPerSide,
            unit = unit
        )
    }
}
