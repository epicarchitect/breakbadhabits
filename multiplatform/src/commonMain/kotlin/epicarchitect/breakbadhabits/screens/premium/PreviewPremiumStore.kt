package epicarchitect.breakbadhabits.screens.premium

import epicarchitect.breakbadhabits.premium.PremiumIntroOffer
import epicarchitect.breakbadhabits.premium.PremiumProduct
import epicarchitect.breakbadhabits.premium.PremiumProductId
import epicarchitect.breakbadhabits.premium.PremiumPromotion
import epicarchitect.breakbadhabits.premium.PremiumState
import epicarchitect.breakbadhabits.premium.PremiumStore
import epicarchitect.breakbadhabits.premium.PurchaseOutcome
import epicarchitect.breakbadhabits.premium.RestoreOutcome
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.flow.MutableStateFlow

internal class PreviewPremiumStore(
    private val products: List<PremiumProduct>,
    override val purchasesAvailable: Boolean,
) : PremiumStore {
    override val premiumState = MutableStateFlow<PremiumState>(PremiumState.NotActive)

    override suspend fun loadProducts(): List<PremiumProduct> = products

    override suspend fun purchase(productId: PremiumProductId): PurchaseOutcome = PurchaseOutcome.Success

    override suspend fun restorePurchases(): RestoreOutcome = RestoreOutcome.Success
}

internal fun previewYearProduct(promotion: PremiumPromotion?, introOffer: PremiumIntroOffer?) = PremiumProduct(
    id = PremiumProductId.Year,
    priceLabel = "2 990 ₽",
    monthlyPriceLabel = "249 ₽",
    savingsAmountLabel = "2 890 ₽",
    trialDays = null,
    priceMinorUnits = 299_000,
    promotion = promotion,
    introOffer = introOffer,
)

internal fun previewMonthProduct(trialDays: Int?, promotion: PremiumPromotion?, introOffer: PremiumIntroOffer?) =
    PremiumProduct(
        id = PremiumProductId.Month,
        priceLabel = "490 ₽",
        monthlyPriceLabel = null,
        savingsAmountLabel = null,
        trialDays = trialDays,
        priceMinorUnits = 49_000,
        promotion = promotion,
        introOffer = introOffer,
    )

internal fun previewLifetimeProduct(promotion: PremiumPromotion?) = PremiumProduct(
    id = PremiumProductId.Lifetime,
    priceLabel = "5 990 ₽",
    monthlyPriceLabel = null,
    savingsAmountLabel = null,
    trialDays = null,
    priceMinorUnits = 599_000,
    promotion = promotion,
    introOffer = null,
)

internal fun previewPromotion(basePriceLabel: String, percent: Int) = PremiumPromotion(
    basePriceLabel = basePriceLabel,
    percent = percent,
    endDate = null,
)

internal val previewTrialProducts = persistentListOf(
    previewYearProduct(promotion = null, introOffer = null),
    previewMonthProduct(trialDays = 3, promotion = null, introOffer = null),
    previewLifetimeProduct(promotion = null),
)

internal val previewPromoProducts = persistentListOf(
    previewYearProduct(promotion = null, introOffer = null),
    previewMonthProduct(
        trialDays = 3,
        promotion = previewPromotion(
            basePriceLabel = "980 ₽",
            percent = 50,
        ),
        introOffer = null,
    ),
    previewLifetimeProduct(promotion = null),
)

internal val previewIntroProducts = persistentListOf(
    previewYearProduct(
        promotion = null,
        introOffer = PremiumIntroOffer(
            priceLabel = "1 990 ₽",
            nextPriceLabel = "2 990 ₽",
        ),
    ),
    previewMonthProduct(
        trialDays = 3,
        promotion = previewPromotion(
            basePriceLabel = "980 ₽",
            percent = 50,
        ),
        introOffer = PremiumIntroOffer(
            priceLabel = "149 ₽",
            nextPriceLabel = "490 ₽",
        ),
    ),
    previewLifetimeProduct(promotion = null),
)

internal val previewYearPromoProducts = persistentListOf(
    previewYearProduct(
        promotion = previewPromotion(
            basePriceLabel = "3 990 ₽",
            percent = 25,
        ),
        introOffer = null,
    ),
    previewMonthProduct(trialDays = 3, promotion = null, introOffer = null),
    previewLifetimeProduct(promotion = null),
)

internal val previewLifetimePromoProducts = persistentListOf(
    previewYearProduct(promotion = null, introOffer = null),
    previewMonthProduct(trialDays = 3, promotion = null, introOffer = null),
    previewLifetimeProduct(
        promotion = previewPromotion(
            basePriceLabel = "9 990 ₽",
            percent = 40,
        ),
    ),
)
