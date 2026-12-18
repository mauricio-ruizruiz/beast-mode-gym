package com.beastmode.gym.domain.model

data class PlateCount(
    val weightKg: Double,
    val count: Int
)

data class PlateResult(
    val targetKg: Double,
    val achievableKg: Double,
    val perSide: List<PlateCount>,
    val remainderKg: Double
)

/**
 * Computes plates per side for a standard 20 kg Olympic barbell.
 */
object PlateCalculator {
    const val BAR_WEIGHT_KG = 20.0
    val AVAILABLE_PLATES_KG = listOf(25.0, 20.0, 15.0, 10.0, 5.0, 2.5, 1.25)

    fun calculate(targetTotalKg: Double): PlateResult {
        if (targetTotalKg <= BAR_WEIGHT_KG) {
            return PlateResult(
                targetKg = targetTotalKg,
                achievableKg = BAR_WEIGHT_KG,
                perSide = emptyList(),
                remainderKg = 0.0
            )
        }

        var remainingPerSide = (targetTotalKg - BAR_WEIGHT_KG) / 2.0
        val perSide = mutableListOf<PlateCount>()

        for (plate in AVAILABLE_PLATES_KG) {
            val count = ((remainingPerSide + 1e-6) / plate).toInt()
            if (count > 0) {
                perSide.add(PlateCount(weightKg = plate, count = count))
                remainingPerSide -= count * plate
            }
        }

        val perSideWeight = perSide.sumOf { it.weightKg * it.count }
        val achievable = BAR_WEIGHT_KG + (2.0 * perSideWeight)
        val remainder = (targetTotalKg - achievable).coerceAtLeast(0.0)

        return PlateResult(
            targetKg = targetTotalKg,
            achievableKg = achievable,
            perSide = perSide,
            remainderKg = remainder
        )
    }
}
