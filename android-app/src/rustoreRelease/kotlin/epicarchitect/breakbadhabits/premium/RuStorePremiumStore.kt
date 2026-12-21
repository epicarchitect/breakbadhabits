package epicarchitect.breakbadhabits.premium

import epicarchitect.breakbadhabits.database.PremiumStatus
import epicarchitect.breakbadhabits.infrastructure.AnalyticsOperator
import epicarchitect.breakbadhabits.infrastructure.AppDatabase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import ru.rustore.sdk.core.tasks.Task
import ru.rustore.sdk.core.util.toSuspendResult
import ru.rustore.sdk.pay.RuStorePayClient
import ru.rustore.sdk.pay.model.AcknowledgementState
import ru.rustore.sdk.pay.model.ProductPurchase
import ru.rustore.sdk.pay.model.ProductPurchaseParams
import ru.rustore.sdk.pay.model.ProductPurchaseStatus
import ru.rustore.sdk.pay.model.Purchase
import ru.rustore.sdk.pay.model.RuStorePaymentException
import ru.rustore.sdk.pay.model.SdkTheme
import ru.rustore.sdk.pay.model.SubscriptionPurchase
import ru.rustore.sdk.pay.model.SubscriptionPurchaseStatus
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlin.time.toKotlinInstant
import ru.rustore.sdk.pay.model.ProductId as StoreProductId

class RuStorePremiumStore : PremiumStore {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    override val purchasesAvailable = true
    override val premiumState = AppDatabase.premiumStatusDao.get().map { status ->
        if (status != null && status.expiresAt > Clock.System.now()) {
            PremiumState.Active(status = status)
        } else {
            PremiumState.NotActive
        }
    }.stateIn(
        scope = scope,
        started = SharingStarted.Eagerly,
        initialValue = PremiumState.Loading,
    )

    init {
        scope.launch {
            try {
                refreshPurchases(timeout = StoreOperationTimeout)
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Throwable) {
            }
        }
    }

    override suspend fun loadProducts(): List<StoreProduct> {
        val rawProducts = RuStorePayClient.instance
            .getProductInteractor()
            .getProducts(ProductId.entries.map { StoreProductId(it.id) })
            .awaitResult(timeout = 30.seconds)
        val products = rawProducts.mapNotNull { it.toStoreProduct() }
        val savings = savingsAmountLabel(
            savings = premiumYearSavings(
                monthly = products.find { it.id == ProductId.Month },
                year = products.find { it.id == ProductId.Year },
            ),
            rawProducts = rawProducts,
        )

        return products.map { product ->
            if (product is StoreProduct.Subscription && product.id == ProductId.Year) {
                product.copy(savingsAmountLabel = savings)
            } else {
                product
            }
        }
    }

    override suspend fun purchase(productId: ProductId): PurchaseOutcome {
        val cancellationTracker = PurchaseCancellationTracker()
        return try {
            RuStorePayClient.instance
                .getPurchaseInteractor()
                .purchase(
                    params = ProductPurchaseParams(
                        productId = StoreProductId(productId.id),
                        quantity = null,
                        orderId = null,
                        developerPayload = null,
                        appUserId = null,
                        appUserEmail = null,
                    ),
                    sdkTheme = SdkTheme.DARK,
                    purchaseEventListener = cancellationTracker,
                )
                .awaitResult(timeout = 15.minutes)
            val status = awaitConfirmedPurchase()
            if (status == null) {
                return PurchaseOutcome.Pending
            }
            PurchaseOutcome.Success
        } catch (_: RuStorePaymentException.ProductPurchaseCancelled) {
            PurchaseOutcome.Cancelled
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (exception: Exception) {
            if (cancellationTracker.cancelled) {
                PurchaseOutcome.Cancelled
            } else {
                PurchaseOutcome.Failed(exception.toPurchaseFailure(productId.id))
            }
        }
    }

    override suspend fun restorePurchases(): RestoreOutcome {
        val status = try {
            refreshPurchases(timeout = StoreOperationTimeout)
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (exception: Exception) {
            return RestoreOutcome.Failed(
                reason = RestoreFailureReason.StoreError,
                details = exception.message ?: exception::class.simpleName,
            )
        }

        return if (status != null) {
            RestoreOutcome.Success
        } else {
            RestoreOutcome.Failed(
                reason = RestoreFailureReason.NoPurchases,
                details = null,
            )
        }
    }

    private suspend fun refreshPurchases(timeout: Duration): PremiumStatus? {
        val purchases = RuStorePayClient.instance
            .getPurchaseInteractor()
            .getPurchases()
            .awaitResult(timeout = timeout)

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

    private suspend fun awaitConfirmedPurchase(): PremiumStatus? {
        var lastError: Exception? = null
        val status = withTimeoutOrNull(PurchaseConfirmationTimeout) {
            var status: PremiumStatus? = null
            while (status == null) {
                status = try {
                    refreshPurchases(timeout = PurchaseStatusCheckTimeout)
                } catch (cancellation: CancellationException) {
                    throw cancellation
                } catch (exception: Exception) {
                    lastError = exception
                    null
                }
                if (status == null) {
                    delay(PendingStatusPollInterval)
                }
            }
            status
        }
        if (status == null) {
            lastError?.let { AnalyticsOperator.logError(it) }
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
                            developerPayload = null,
                        )
                        .awaitResult(timeout = 30.seconds)
                } catch (cancellation: CancellationException) {
                    throw cancellation
                } catch (exception: Exception) {
                    AnalyticsOperator.logError(exception)
                }
            }
        }
    }
}

private val StoreOperationTimeout = 30.seconds
private val PurchaseConfirmationTimeout = 5.seconds
private val PurchaseStatusCheckTimeout = 2.seconds
private val PendingStatusPollInterval = 500.milliseconds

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
            ?: message?.takeIf { it.isNotBlank() },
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

private fun Throwable.purchaseErrorCode() = findCause<RuStorePaymentException.RuStorePaymentNetworkException>()
    ?.code
    ?.takeIf { it.isNotBlank() }

private fun String.purchaseFailureReason() = when {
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

private suspend fun <T : Any> Task<T>.awaitResult(timeout: Duration): T = withTimeoutOrNull(timeout) {
    toSuspendResult().getOrThrow()
} ?: error("RuStore operation timed out")

private fun List<Purchase>.toPremiumStatus(now: Instant): PremiumStatus? {
    val lifetime = filterIsInstance<ProductPurchase>().firstOrNull {
        it.productId.value == ProductId.Lifetime.id &&
            (
                it.status == ProductPurchaseStatus.CONFIRMED ||
                    it.status == ProductPurchaseStatus.PAID
                )
    }

    if (lifetime != null) {
        return PremiumStatus(
            expiresAt = Instant.DISTANT_FUTURE,
        )
    }

    val activeSubscription = filterIsInstance<SubscriptionPurchase>()
        .filter { purchase ->
            purchase.productId.value == ProductId.Month.id ||
                purchase.productId.value == ProductId.Year.id
        }
        .filter { purchase ->
            val isUnexpired = purchase.expirationDate.toInstant().toKotlinInstant() > now
            isUnexpired && (
                purchase.status == SubscriptionPurchaseStatus.ACTIVE ||
                    (
                        purchase.status == SubscriptionPurchaseStatus.PAUSED &&
                            purchase.gracePeriodEnabled
                        )
                )
        }
        .maxByOrNull { it.expirationDate.toInstant().toKotlinInstant() }

    return activeSubscription?.let { purchase ->
        PremiumStatus(
            expiresAt = purchase.expirationDate.toInstant().toKotlinInstant(),
        )
    }
}
