package epicarchitect.breakbadhabits.screens.premium

import epicarchitect.breakbadhabits.premium.IntroOffer
import epicarchitect.breakbadhabits.premium.PremiumState
import epicarchitect.breakbadhabits.premium.PremiumStore
import epicarchitect.breakbadhabits.premium.ProductId
import epicarchitect.breakbadhabits.premium.Promotion
import epicarchitect.breakbadhabits.premium.PurchaseOutcome
import epicarchitect.breakbadhabits.premium.RestoreOutcome
import epicarchitect.breakbadhabits.premium.StoreProduct
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.flow.MutableStateFlow

internal class PreviewPremiumStore(
    private val products: List<StoreProduct>,
    override val purchasesAvailable: Boolean,
) : PremiumStore {
    override val premiumState = MutableStateFlow<PremiumState>(PremiumState.NotActive)

    override suspend fun loadProducts(): List<StoreProduct> = products

    override suspend fun purchase(productId: ProductId): PurchaseOutcome = PurchaseOutcome.Success

    override suspend fun restorePurchases(): RestoreOutcome = RestoreOutcome.Success
}

internal fun previewYearProduct(
    promotion: Promotion?,
    introOffer: IntroOffer?,
) = StoreProduct.Subscription(
    id = ProductId.Year,
    priceLabel = "2 990 ₽",
    monthlyPriceLabel = "249 ₽",
    savingsAmountLabel = "2 890 ₽",
    trialDays = null,
    priceMinorUnits = 299_000,
    promotion = promotion,
    introOffer = introOffer,
)

internal fun previewMonthProduct(
    trialDays: Int?,
    promotion: Promotion?,
    introOffer: IntroOffer?,
) = StoreProduct.Subscription(
    id = ProductId.Month,
    priceLabel = "490 ₽",
    monthlyPriceLabel = null,
    savingsAmountLabel = null,
    trialDays = trialDays,
    priceMinorUnits = 49_000,
    promotion = promotion,
    introOffer = introOffer,
)

internal fun previewLifetimeProduct(promotion: Promotion?) = StoreProduct.OneTime(
    id = ProductId.Lifetime,
    priceLabel = "5 990 ₽",
    priceMinorUnits = 599_000,
    promotion = promotion,
)

internal fun previewPromotion(
    basePriceLabel: String,
    percent: Int,
) = Promotion(
    basePriceLabel = basePriceLabel,
    percent = percent,
    endDate = null,
)

internal val previewTrialProducts: ImmutableList<StoreProduct> = persistentListOf(
    previewYearProduct(promotion = null, introOffer = null),
    previewMonthProduct(trialDays = 3, promotion = null, introOffer = null),
    previewLifetimeProduct(promotion = null),
)

internal val previewPromoProducts: ImmutableList<StoreProduct> = persistentListOf(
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

internal val previewIntroProducts: ImmutableList<StoreProduct> = persistentListOf(
    previewYearProduct(
        promotion = null,
        introOffer = IntroOffer(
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
        introOffer = IntroOffer(
            priceLabel = "149 ₽",
            nextPriceLabel = "490 ₽",
        ),
    ),
    previewLifetimeProduct(promotion = null),
)

internal val previewYearPromoProducts: ImmutableList<StoreProduct> = persistentListOf(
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

internal val previewLifetimePromoProducts: ImmutableList<StoreProduct> = persistentListOf(
    previewYearProduct(promotion = null, introOffer = null),
    previewMonthProduct(trialDays = 3, promotion = null, introOffer = null),
    previewLifetimeProduct(
        promotion = previewPromotion(
            basePriceLabel = "9 990 ₽",
            percent = 40,
        ),
    ),
)
