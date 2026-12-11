package epicarchitect.breakbadhabits.premium

import kotlin.time.Instant

enum class ProductId(val id: String) {
    Lifetime("premium_lifetime"),
    Month("premium_month"),
    Year("premium_year"),
}

sealed interface StoreProduct {
    val id: ProductId
    val priceLabel: String
    val priceMinorUnits: Int?
    val promotion: Promotion?

    data class Subscription(
        override val id: ProductId,
        override val priceLabel: String,
        override val priceMinorUnits: Int?,
        override val promotion: Promotion?,
        val trialDays: Int?,
        val monthlyPriceLabel: String?,
        val savingsAmountLabel: String?,
        val introOffer: IntroOffer?,
    ) : StoreProduct

    data class OneTime(
        override val id: ProductId,
        override val priceLabel: String,
        override val priceMinorUnits: Int?,
        override val promotion: Promotion?,
    ) : StoreProduct
}

data class Promotion(
    val basePriceLabel: String,
    val percent: Int?,
    val endDate: Instant?,
)

data class IntroOffer(
    val priceLabel: String,
    val nextPriceLabel: String,
)
