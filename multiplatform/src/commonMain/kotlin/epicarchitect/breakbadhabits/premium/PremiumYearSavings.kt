package epicarchitect.breakbadhabits.premium

import kotlin.math.roundToInt

private const val MIN_SAVINGS_MINOR_UNITS = 100L

data class PremiumYearSavings(
    val amountMinorUnits: Int,
    val discountPercent: Int?,
)

fun premiumYearSavings(
    monthly: PremiumProduct?,
    year: PremiumProduct?,
): PremiumYearSavings? {
    val monthlyPrice = monthly?.priceMinorUnits
    val yearPrice = year?.priceMinorUnits
    if (monthlyPrice == null || yearPrice == null) return null

    return if (monthlyPrice <= 0 || yearPrice <= 0) {
        null
    } else {
        val fullYearPrice = monthlyPrice.toLong() * 12L
        val amount = fullYearPrice - yearPrice
        val discountPercent = ((1.0 - yearPrice.toDouble() / fullYearPrice.toDouble()) * 100.0)
            .roundToInt()
            .takeIf { it in 1..99 }

        if (amount in MIN_SAVINGS_MINOR_UNITS..Int.MAX_VALUE.toLong()) {
            PremiumYearSavings(
                amountMinorUnits = amount.toInt(),
                discountPercent = discountPercent,
            )
        } else {
            null
        }
    }
}
