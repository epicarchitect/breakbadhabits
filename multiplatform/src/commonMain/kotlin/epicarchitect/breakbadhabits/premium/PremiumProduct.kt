package epicarchitect.breakbadhabits.premium

import kotlin.time.Instant

enum class PremiumProductId(val id: String) {
    Lifetime("premium_lifetime"),
    Month("premium_month"),
    Year("premium_year"),
}

data class PremiumProduct(
    val id: PremiumProductId,
    val priceLabel: String,
    val monthlyPriceLabel: String?,
    val savingsAmountLabel: String?,
    val trialDays: Int?,
    val priceMinorUnits: Int?,
    val promotion: PremiumPromotion?,
    val introOffer: PremiumIntroOffer?,
)

data class PremiumPromotion(
    val basePriceLabel: String,
    val percent: Int?,
    val endDate: Instant?,
)

data class PremiumIntroOffer(
    val priceLabel: String,
    val nextPriceLabel: String,
)
