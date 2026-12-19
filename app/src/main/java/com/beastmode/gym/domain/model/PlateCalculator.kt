package com.beastmode.gym.domain.model

enum class BarbellType(
    val displayName: String,
    val weightKg: Double,
    val weightLbs: Double
) {
    OLYMPIC("Olímpica", 20.0, 45.0),
    STANDARD("Corta / Estándar", 15.0, 35.0),
    EZ_BAR("Barra Z", 10.0, 22.0)
}

data class PlateCount(
    val weight: Double,
    val count: Int
)

data class PlateResult(
    val barWeight: Double,
    val targetTotal: Double,
    val achievableTotal: Double,
    val perSide: List<PlateCount>,
    val remainder: Double,
    val unit: String
)

/**
 * Computes plate breakdown per side for Olympic (20kg/45lb), Standard (15kg/35lb), and EZ (10kg/22lb) bars
 * in either KG or LBS.
 */
object PlateCalculator {
    const val BAR_WEIGHT_KG = 20.0
    val AVAILABLE_PLATES_KG = listOf(25.0, 20.0, 15.0, 10.0, 5.0, 2.5, 1.25)
    val AVAILABLE_PLATES_LBS = listOf(45.0, 35.0, 25.0, 10.0, 5.0, 2.5)

    fun calculate(
        targetTotal: Double,
        barbellType: BarbellType = BarbellType.OLYMPIC,
        unit: String = "KG"
    ): PlateResult {
        val isLbs = unit.equals("LBS", ignoreCase = true)
        val barWeight = if (isLbs) barbellType.weightLbs else barbellType.weightKg
        val plates = if (isLbs) AVAILABLE_PLATES_LBS else AVAILABLE_PLATES_KG

        if (targetTotal <= barWeight) {
            return PlateResult(
                barWeight = barWeight,
                targetTotal = targetTotal,
                achievableTotal = barWeight,
                perSide = emptyList(),
                remainder = 0.0,
                unit = if (isLbs) "LBS" else "KG"
            )
        }

        var remainingPerSide = (targetTotal - barWeight) / 2.0
        val perSide = mutableListOf<PlateCount>()

        for (plate in plates) {
            val count = ((remainingPerSide + 1e-6) / plate).toInt()
            if (count > 0) {
                perSide.add(PlateCount(weight = plate, count = count))
                remainingPerSide -= count * plate
            }
        }

        val perSideSum = perSide.sumOf { it.weight * it.count }
        val achievable = barWeight + (2.0 * perSideSum)
        val remainder = (targetTotal - achievable).coerceAtLeast(0.0)

        return PlateResult(
            barWeight = barWeight,
            targetTotal = targetTotal,
            achievableTotal = achievable,
            perSide = perSide,
            remainder = remainder,
            unit = if (isLbs) "LBS" else "KG"
        )
    }
}
