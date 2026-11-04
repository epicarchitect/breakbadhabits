package epicarchitect.breakbadhabits.premium

import epicarchitect.breakbadhabits.database.PremiumStatus
import epicarchitect.breakbadhabits.infrastructure.AppDatabase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import ru.rustore.sdk.core.tasks.Task
import ru.rustore.sdk.core.util.toSuspendResult
import ru.rustore.sdk.pay.RuStorePayClient
import ru.rustore.sdk.pay.callback.PurchaseEventListener
import ru.rustore.sdk.pay.model.AcknowledgementState
import ru.rustore.sdk.pay.model.InvoiceId
import ru.rustore.sdk.pay.model.MainPeriod
import ru.rustore.sdk.pay.model.Product
import ru.rustore.sdk.pay.model.ProductId
import ru.rustore.sdk.pay.model.ProductPurchase
import ru.rustore.sdk.pay.model.ProductPurchaseParams
import ru.rustore.sdk.pay.model.ProductPurchaseStatus
import ru.rustore.sdk.pay.model.PromoPeriod
import ru.rustore.sdk.pay.model.PromotionInfo
import ru.rustore.sdk.pay.model.Purchase
import ru.rustore.sdk.pay.model.PurchaseId
import ru.rustore.sdk.pay.model.RuStorePaymentException
import ru.rustore.sdk.pay.model.SdkTheme
import ru.rustore.sdk.pay.model.SubscriptionPurchase
import ru.rustore.sdk.pay.model.SubscriptionPurchaseStatus
import ru.rustore.sdk.pay.model.TrialPeriod
import kotlin.math.roundToInt
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlin.time.toKotlinInstant

class RuStorePremiumStore : PremiumStore {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    override val purchasesAvailable = true
    override val premiumState = AppDatabase.premiumStatusDao.get().map { status ->
        if (status != null && status.expiresAt > Clock.System.now()) {
            PremiumState.Active
        } else {
            PremiumState.NotActive
        }
    }.stateIn(
        scope = scope,
        started = SharingStarted.Eagerly,
        initialValue = PremiumState.Loading
    )

    init {
        scope.launch {
            try {
                refreshPurchases()
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Throwable) {
            }
        }
    }

    override suspend fun loadProducts(): List<PremiumProduct> {
        val rawProducts = RuStorePayClient.instance
            .getProductInteractor()
            .getProducts(PremiumProductId.entries.map { ProductId(it.id) })
            .awaitResult()
        val products = rawProducts.mapNotNull { it.toPremiumProduct() }
        val savings = savingsAmountLabel(
            savings = premiumYearSavings(
                monthly = products.find { it.id == PremiumProductId.Month },
                year = products.find { it.id == PremiumProductId.Year }
            ),
            rawProducts = rawProducts
        )

        return products.map { product ->
            if (product.id == PremiumProductId.Year) {
                product.copy(savingsAmountLabel = savings)
            } else {
                product
            }
        }
    }

    override suspend fun purchase(productId: PremiumProductId): PurchaseOutcome {
        val cancellationTracker = PurchaseCancellationTracker()
        return try {
            RuStorePayClient.instance
                .getPurchaseInteractor()
                .purchase(
                    params = ProductPurchaseParams(
                        ProductId(productId.id),
                        null,
                        null,
                        null,
                        null,
                        null
                    ),
                    sdkTheme = SdkTheme.DARK,
                    purchaseEventListener = cancellationTracker
                )
                .awaitResult(timeout = 15.minutes)
            val status = try {
                refreshPurchases()
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Throwable) {
                null
            }
            if (status == null) {
                return PurchaseOutcome.Pending
            }
            PurchaseOutcome.Success
        } catch (_: RuStorePaymentException.ProductPurchaseCancelled) {
            PurchaseOutcome.Cancelled
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (throwable: Throwable) {
            if (cancellationTracker.cancelled) {
                PurchaseOutcome.Cancelled
            } else {
                PurchaseOutcome.Failed(throwable.toPurchaseFailure(productId.id))
            }
        }
    }

    override suspend fun restorePurchases(): RestoreOutcome {
        val status = try {
            refreshPurchases()
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (throwable: Throwable) {
            return RestoreOutcome.Failed(
                reason = RestoreFailureReason.StoreError,
                details = throwable.message ?: throwable::class.simpleName
            )
        }

        return if (status != null) {
            RestoreOutcome.Success
        } else {
            RestoreOutcome.Failed(
                reason = RestoreFailureReason.NoPurchases,
                details = null
            )
        }
    }

    private suspend fun refreshPurchases(): PremiumStatus? {
        val purchases = RuStorePayClient.instance
            .getPurchaseInteractor()
            .getPurchases()
            .awaitResult()

        acknowledgePurchases(purchases)
        val now = Clock.System.now()
        val status = purchases.toPremiumStatus(now)
            ?.takeIf { it.expiresAt > now }

        if (status != null) {
            AppDatabase.premiumStatusDao.save(status)
        } else {
            AppDatabase.premiumStatusDao.clear()
        }

        return status
    }

    private suspend fun acknowledgePurchases(purchases: List<Purchase>) {
        purchases.forEach { purchase ->
            val acknowledgementState = when (purchase) {
                is ProductPurchase -> purchase.acknowledgementState
                is SubscriptionPurchase -> purchase.acknowledgementState
                else -> null
            }
            if (acknowledgementState == AcknowledgementState.PENDING) {
                try {
                    RuStorePayClient.instance
                        .getPurchaseInteractor()
                        .updateAcknowledgementState(
                            purchaseId = purchase.purchaseId,
                            state = AcknowledgementState.ACKNOWLEDGED,
                            developerPayload = null
                        )
                        .awaitResult()
                } catch (cancellation: CancellationException) {
                    throw cancellation
                } catch (_: Throwable) {
                }
            }
        }
    }
}

private class PurchaseCancellationTracker : PurchaseEventListener {
    @Volatile
    var cancelled = false

    override fun onPurchaseCancelled(purchaseId: PurchaseId?, invoiceId: InvoiceId?) {
        cancelled = true
    }

    override fun onPurchaseCreated(purchaseId: PurchaseId, invoiceId: InvoiceId) = Unit

    override fun onPaymentStarted(purchaseId: PurchaseId, invoiceId: InvoiceId) = Unit

    override fun onPaymentCompleted(purchaseId: PurchaseId, invoiceId: InvoiceId) = Unit

    override fun onPaymentFailed(purchaseId: PurchaseId?, invoiceId: InvoiceId?) = Unit
}

private fun Throwable.toPurchaseFailure(productId: String): PurchaseFailure {
    val purchaseException = findCause<RuStorePaymentException.ProductPurchaseException>()
    val networkException = findCause<RuStorePaymentException.RuStorePaymentNetworkException>()

    return PurchaseFailure(
        reason = purchaseFailureReason(),
        productId = purchaseException?.productId?.value ?: productId,
        purchaseId = purchaseException?.purchaseId?.value,
        orderId = purchaseException?.orderId?.value,
        invoiceId = purchaseException?.invoiceId?.value,
        errorCode = networkException?.code?.takeIf { it.isNotBlank() }
            ?: this::class.simpleName,
        technicalMessage = purchaseException?.cause?.message?.takeIf { it.isNotBlank() }
            ?: message?.takeIf { it.isNotBlank() }
    )
}

private fun Throwable.purchaseFailureReason(): PurchaseFailureReason {
    purchaseErrorCode()?.let { return it.purchaseFailureReason() }

    return when {
        findCause<RuStorePaymentException.RuStorePaymentNetworkException>() != null ->
            PurchaseFailureReason.Network

        findCause<RuStorePaymentException.RuStorePayInvalidActivePurchase>() != null ->
            PurchaseFailureReason.AlreadyActive

        findCause<RuStorePaymentException.RuStorePayInvalidConsoleAppId>() != null ->
            PurchaseFailureReason.Unavailable

        findCause<RuStorePaymentException.RuStorePaySignatureException>() != null ||
                findCause<RuStorePaymentException.RuStorePayClientNotCreated>() != null ||
                findCause<RuStorePaymentException.RuStorePayClientAlreadyExist>() != null ||
                findCause<RuStorePaymentException.ApplicationSchemeWasNotProvided>() != null ->
            PurchaseFailureReason.Unavailable

        findCause<RuStorePaymentException.ProductPurchaseException>() != null ->
            PurchaseFailureReason.PaymentDeclined

        findCause<RuStorePaymentException.EmptyPaymentTokenException>() != null ||
                findCause<RuStorePaymentException.InvalidCardBindingIdException>() != null ->
            PurchaseFailureReason.PaymentDeclined

        else -> PurchaseFailureReason.Unknown
    }
}

private fun Throwable.purchaseErrorCode(): String? =
    findCause<RuStorePaymentException.RuStorePaymentNetworkException>()
        ?.code
        ?.takeIf { it.isNotBlank() }

private fun String.purchaseFailureReason(): PurchaseFailureReason = when {
    this in setOf("4000002", "4000016", "4040005") ->
        PurchaseFailureReason.Unavailable

    this in setOf("4000003", "4030002") ->
        PurchaseFailureReason.Blocked

    this in setOf("4000020", "4000021", "4000041") ->
        PurchaseFailureReason.AlreadyActive

    this == "4000025" ->
        PurchaseFailureReason.NoPaymentMethod

    startsWith("401") ->
        PurchaseFailureReason.SignInRequired

    this in setOf("4040002", "4040003", "4040004") ->
        PurchaseFailureReason.PaymentSystem

    startsWith("5") ->
        PurchaseFailureReason.Unavailable

    else -> PurchaseFailureReason.Unknown
}

private inline fun <reified T : Throwable> Throwable.findCause(): T? =
    generateSequence(this) { it.cause }.filterIsInstance<T>().firstOrNull()

private suspend fun <T : Any> Task<T>.awaitResult(
    timeout: Duration = 30.seconds
): T = withTimeoutOrNull(timeout) {
    toSuspendResult().getOrThrow()
} ?: error("RuStore operation timed out")

private fun Product.toPremiumProduct(): PremiumProduct? {
    val productId = PremiumProductId.entries.firstOrNull {
        it.id == this.productId.value
    } ?: return null

    val priceMinorUnits = price?.value

    return PremiumProduct(
        id = productId,
        priceLabel = displayPriceLabel(
            priceMinorUnits = priceMinorUnits,
            currencyCode = currency.value,
            fallback = amountLabel.value
        ),
        monthlyPriceLabel = if (productId == PremiumProductId.Year) {
            priceMinorUnits?.let {
                formatWholePrice(
                    minorUnits = (it / 12.0).roundToInt(),
                    currencyCode = currency.value
                )
            }
        } else {
            null
        },
        savingsAmountLabel = null,
        trialDays = if (productId == PremiumProductId.Month) trialPeriodDays() else null,
        priceMinorUnits = priceMinorUnits,
        promotion = promotionInfo?.toPremiumPromotion(
            currentPriceMinorUnits = priceMinorUnits,
            currencyCode = currency.value
        ),
        introOffer = introOffer(currency.value)
    )
}

private fun savingsAmountLabel(
    savings: PremiumYearSavings?,
    rawProducts: List<Product>
): String? {
    val amount = savings?.amountMinorUnits ?: return null

    val currencyCode = rawProducts
        .firstOrNull { it.productId.value == PremiumProductId.Year.id }
        ?.currency
        ?.value
        ?: return null
    return formatWholePrice(amount, currencyCode)
}

private fun Product.introOffer(currencyCode: String): PremiumIntroOffer? {
    val promo = subscriptionInfo
        ?.periods
        ?.filterIsInstance<PromoPeriod>()
        ?.firstOrNull { it.price > 0 }
        ?: return null
    val nextPrice = subscriptionInfo
        ?.periods
        ?.filterIsInstance<MainPeriod>()
        ?.firstOrNull()
        ?.price
        ?: price?.value
        ?: return null
    if (promo.price >= nextPrice) return null

    return PremiumIntroOffer(
        priceLabel = formatWholePrice(promo.price, currencyCode),
        nextPriceLabel = formatWholePrice(nextPrice, currencyCode)
    )
}


private fun displayPriceLabel(
    priceMinorUnits: Int?,
    currencyCode: String,
    fallback: String
): String = priceMinorUnits
    ?.let { formatWholePrice(minorUnits = it, currencyCode = currencyCode) }
    ?: fallback

private fun formatWholePrice(minorUnits: Int, currencyCode: String): String {
    val wholeUnits = (minorUnits / 100.0).roundToInt()
    val symbol = when (currencyCode.trim().uppercase()) {
        "RUB" -> "₽"
        "BYN" -> "Br"
        "KZT" -> "₸"
        else -> currencyCode.trim().uppercase()
    }
    return "$wholeUnits".groupedDigits() + "\u00A0" + symbol
}

private fun String.groupedDigits(): String =
    reversed().chunked(3).joinToString("\u00A0").reversed()

private fun PromotionInfo.toPremiumPromotion(
    currentPriceMinorUnits: Int?,
    currencyCode: String
): PremiumPromotion? {
    val currentPrice = currentPriceMinorUnits ?: return null
    val basePrice = basePrice.value
    if (basePrice <= currentPrice) return null

    return PremiumPromotion(
        basePriceLabel = formatWholePrice(basePrice, currencyCode),
        percent = ((1.0 - currentPrice.toDouble() / basePrice) * 100.0)
            .roundToInt()
            .takeIf { it in 1..99 },
        endDate = endDate?.toInstant()?.toKotlinInstant()
    )
}

private fun Product.trialPeriodDays(): Int? = subscriptionInfo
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
    toIntOrNull()?.let { return it.takeIf { days -> days > 0 } }

    val match = Regex("""P(?:(\d+)Y)?(?:(\d+)M)?(?:(\d+)W)?(?:(\d+)D)?""")
        .matchEntire(this)
        ?: return null

    val years = match.groupValues[1].toIntOrNull() ?: 0
    val months = match.groupValues[2].toIntOrNull() ?: 0
    val weeks = match.groupValues[3].toIntOrNull() ?: 0
    val days = match.groupValues[4].toIntOrNull() ?: 0
    val totalDays = years * 365 + months * 30 + weeks * 7 + days

    return totalDays.takeIf { it > 0 }
}

private fun List<Purchase>.toPremiumStatus(now: Instant): PremiumStatus? {
    val lifetime = filterIsInstance<ProductPurchase>().firstOrNull {
        it.productId.value == PremiumProductId.Lifetime.id &&
                (it.status == ProductPurchaseStatus.CONFIRMED ||
                        it.status == ProductPurchaseStatus.PAID)
    }

    if (lifetime != null) {
        return PremiumStatus(
            expiresAt = Instant.DISTANT_FUTURE
        )
    }

    val activeSubscription = filterIsInstance<SubscriptionPurchase>()
        .filter { purchase ->
            purchase.productId.value == PremiumProductId.Month.id ||
                    purchase.productId.value == PremiumProductId.Year.id
        }
        .filter { purchase ->
            val isUnexpired = purchase.expirationDate.toInstant().toKotlinInstant() > now
            isUnexpired && (
                    purchase.status == SubscriptionPurchaseStatus.ACTIVE ||
                            (purchase.status == SubscriptionPurchaseStatus.PAUSED &&
                                    purchase.gracePeriodEnabled)
                    )
        }
        .maxByOrNull { it.expirationDate.toInstant().toKotlinInstant() }

    return activeSubscription?.let { purchase ->
        PremiumStatus(
            expiresAt = purchase.expirationDate.toInstant().toKotlinInstant()
        )
    }
}
