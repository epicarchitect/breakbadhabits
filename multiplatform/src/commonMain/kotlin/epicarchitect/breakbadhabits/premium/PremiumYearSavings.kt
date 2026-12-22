package epicarchitect.breakbadhabits.premium

import kotlin.math.roundToInt

// Do not advertise savings below one major currency unit.
private const val MinVisibleSavingsMinorUnits = 100L
private const val MinDiscountPercent = 1
private const val MaxDiscountPercent = 99
private const val PercentMultiplier = 100.0

data class PremiumYearSavings(
    val amountMinorUnits: Int,
    val discountPercent: Int?,
)

fun premiumYearSavings(
    monthly: StoreProduct?,
    year: StoreProduct?,
): PremiumYearSavings? {
    val monthlyPrice = monthly?.priceMinorUnits
    val yearPrice = year?.priceMinorUnits
    if (monthlyPrice == null || yearPrice == null) return null

    return if (monthlyPrice <= 0 || yearPrice <= 0) {
        null
    } else {
        val fullYearPrice = monthlyPrice.toLong() * 12L
        val amount = fullYearPrice - yearPrice
        val discountPercent = priceDiscountPercent(
            currentMinorUnits = yearPrice.toLong(),
            baseMinorUnits = fullYearPrice,
        )

        if (amount in MinVisibleSavingsMinorUnits..Int.MAX_VALUE.toLong()) {
            PremiumYearSavings(
                amountMinorUnits = amount.toInt(),
                discountPercent = discountPercent,
            )
        } else {
            null
        }
    }
}

fun priceDiscountPercent(
    currentMinorUnits: Long,
    baseMinorUnits: Long,
): Int? {
    if (baseMinorUnits <= 0) return null
    return ((1.0 - currentMinorUnits.toDouble() / baseMinorUnits.toDouble()) * PercentMultiplier)
        .roundToInt()
        .takeIf { it in MinDiscountPercent..MaxDiscountPercent }
}
