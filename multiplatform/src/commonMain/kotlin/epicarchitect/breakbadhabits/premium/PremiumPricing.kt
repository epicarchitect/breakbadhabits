package epicarchitect.breakbadhabits.premium

import kotlin.math.roundToInt

data class PremiumYearSavings(
    val amountMinorUnits: Int,
    val discountPercent: Int?
)

fun premiumYearSavings(
    monthly: PremiumProduct?,
    year: PremiumProduct?
): PremiumYearSavings? {
    val monthlyPrice = monthly?.priceMinorUnits ?: return null
    val yearPrice = year?.priceMinorUnits ?: return null
    if (monthlyPrice <= 0 || yearPrice <= 0) return null

    val fullYearPrice = monthlyPrice.toLong() * 12L
    val amount = fullYearPrice - yearPrice
    if (amount !in 100L..Int.MAX_VALUE.toLong()) return null

    val discountPercent = ((1.0 - yearPrice.toDouble() / fullYearPrice.toDouble()) * 100.0)
        .roundToInt()
        .takeIf { it in 1..99 }

    return PremiumYearSavings(
        amountMinorUnits = amount.toInt(),
        discountPercent = discountPercent
    )
}
