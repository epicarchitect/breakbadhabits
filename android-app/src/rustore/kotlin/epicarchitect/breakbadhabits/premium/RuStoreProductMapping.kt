package epicarchitect.breakbadhabits.premium

import ru.rustore.sdk.pay.model.MainPeriod
import ru.rustore.sdk.pay.model.Product
import ru.rustore.sdk.pay.model.PromoPeriod
import ru.rustore.sdk.pay.model.PromotionInfo
import ru.rustore.sdk.pay.model.TrialPeriod
import kotlin.math.roundToInt
import kotlin.time.toKotlinInstant

internal fun Product.toStoreProduct(): StoreProduct? {
    val productId = ProductId.entries.firstOrNull {
        it.id == this.productId.value
    } ?: return null

    val priceMinorUnits = price?.value

    val priceLabel = displayPriceLabel(
        priceMinorUnits = priceMinorUnits,
        currencyCode = currency.value,
        fallback = amountLabel.value,
    )
    val promotion = promotionInfo?.toPromotion(
        currentPriceMinorUnits = priceMinorUnits,
        currencyCode = currency.value,
    )

    return when (productId) {
        ProductId.Lifetime -> StoreProduct.OneTime(
            id = productId,
            priceLabel = priceLabel,
            priceMinorUnits = priceMinorUnits,
            promotion = promotion,
        )

        ProductId.Month, ProductId.Year -> StoreProduct.Subscription(
            id = productId,
            priceLabel = priceLabel,
            priceMinorUnits = priceMinorUnits,
            promotion = promotion,
            trialDays = if (productId == ProductId.Month) trialPeriodDays() else null,
            monthlyPriceLabel = if (productId == ProductId.Year) {
                priceMinorUnits?.let {
                    formatWholePrice(
                        minorUnits = (it / 12.0).roundToInt(),
                        currencyCode = currency.value,
                    )
                }
            } else {
                null
            },
            savingsAmountLabel = null,
            introOffer = introOffer(currency.value),
        )
    }
}

internal fun savingsAmountLabel(
    savings: PremiumYearSavings?,
    rawProducts: List<Product>,
): String? {
    val amount = savings?.amountMinorUnits
    val currencyCode = rawProducts
        .firstOrNull { it.productId.value == ProductId.Year.id }
        ?.currency
        ?.value
    return if (amount == null || currencyCode == null) {
        null
    } else {
        formatWholePrice(minorUnits = amount, currencyCode = currencyCode)
    }
}

private fun Product.introOffer(currencyCode: String): IntroOffer? {
    val promo = subscriptionInfo
        ?.periods
        ?.filterIsInstance<PromoPeriod>()
        ?.firstOrNull { it.price > 0 }
    val nextPrice = subscriptionInfo
        ?.periods
        ?.filterIsInstance<MainPeriod>()
        ?.firstOrNull()
        ?.price
        ?: price?.value

    return if (promo != null && nextPrice != null && promo.price < nextPrice) {
        IntroOffer(
            priceLabel = formatWholePrice(minorUnits = promo.price, currencyCode = currencyCode),
            nextPriceLabel = formatWholePrice(minorUnits = nextPrice, currencyCode = currencyCode),
        )
    } else {
        null
    }
}

private fun displayPriceLabel(
    priceMinorUnits: Int?,
    currencyCode: String,
    fallback: String,
): String = priceMinorUnits
    ?.let { formatWholePrice(minorUnits = it, currencyCode = currencyCode) }
    ?: fallback

private fun formatWholePrice(
    minorUnits: Int,
    currencyCode: String,
): String {
    val wholeUnits = (minorUnits / 100.0).roundToInt()
    val symbol = when (currencyCode.trim().uppercase()) {
        "RUB" -> "₽"
        "BYN" -> "Br"
        "KZT" -> "₸"
        else -> currencyCode.trim().uppercase()
    }
    return "$wholeUnits".groupedDigits() + "\u00A0" + symbol
}

private const val DigitsPerGroup = 3
private const val MinDiscountPercent = 1
private const val MaxDiscountPercent = 99
private const val DaysPerYear = 365
private const val DaysPerMonth = 30
private const val DaysPerWeek = 7

private fun String.groupedDigits() = reversed().chunked(DigitsPerGroup).joinToString("\u00A0").reversed()

private fun PromotionInfo.toPromotion(
    currentPriceMinorUnits: Int?,
    currencyCode: String,
): Promotion? {
    val currentPrice = currentPriceMinorUnits
    val basePrice = basePrice.value

    return if (currentPrice == null || basePrice <= currentPrice) {
        null
    } else {
        Promotion(
            basePriceLabel = formatWholePrice(minorUnits = basePrice, currencyCode = currencyCode),
            percent = ((1.0 - currentPrice.toDouble() / basePrice) * 100.0)
                .roundToInt()
                .takeIf { it in MinDiscountPercent..MaxDiscountPercent },
            endDate = endDate?.toInstant()?.toKotlinInstant(),
        )
    }
}

private fun Product.trialPeriodDays() = subscriptionInfo
    ?.periods
    ?.filterIsInstance<TrialPeriod>()
    ?.firstOrNull()
    ?.duration
    ?.isoDurationDays()
    ?: subscriptionInfo
        ?.periods
        ?.filterIsInstance<PromoPeriod>()
        ?.firstOrNull { it.price == 0 }
        ?.duration
        ?.isoDurationDays()

private fun String.isoDurationDays(): Int? {
    val directDays = toIntOrNull()
    val match = Regex("""P(?:(\d+)Y)?(?:(\d+)M)?(?:(\d+)W)?(?:(\d+)D)?""")
        .matchEntire(this)

    return when {
        directDays != null -> directDays.takeIf { it > 0 }

        match == null -> null

        else -> {
            val years = match.groupValues[1].toIntOrNull() ?: 0
            val months = match.groupValues[2].toIntOrNull() ?: 0
            val weeks = match.groupValues[3].toIntOrNull() ?: 0
            val days = match.groupValues[4].toIntOrNull() ?: 0
            (years * DaysPerYear + months * DaysPerMonth + weeks * DaysPerWeek + days).takeIf { it > 0 }
        }
    }
}
