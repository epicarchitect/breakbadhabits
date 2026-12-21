package epicarchitect.breakbadhabits.premium

import android.app.Activity
import android.app.AlertDialog
import android.app.Application
import android.os.Bundle
import epicarchitect.breakbadhabits.R
import epicarchitect.breakbadhabits.database.PremiumStatus
import epicarchitect.breakbadhabits.infrastructure.AppDatabase
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

private sealed interface MockPurchaseDecision {
    data object Success : MockPurchaseDecision
    data object Pending : MockPurchaseDecision
    data object Cancelled : MockPurchaseDecision
    data class Failed(val reason: PurchaseFailureReason) : MockPurchaseDecision
}

private enum class MockRestoreDecision {
    Success,
    NoPurchases,
    StoreError,
}

class MockPremiumStore(
    application: Application,
) : PremiumStore {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    override val purchasesAvailable = true
    override val premiumState = flow {
        AppDatabase.premiumStatusDao.clear()
        emitAll(
            AppDatabase.premiumStatusDao.get().flatMapLatest { status ->
                premiumStateFlow(status = status)
            },
        )
    }.stateIn(
        scope = scope,
        started = SharingStarted.Eagerly,
        initialValue = PremiumState.Loading,
    )

    private var currentActivity: Activity? = null
    private var pendingDecision: CompletableDeferred<MockPurchaseDecision>? = null
    private var pendingDialog: AlertDialog? = null
    private var pendingRestoreDecision: CompletableDeferred<MockRestoreDecision>? = null
    private var pendingRestoreDialog: AlertDialog? = null

    init {
        application.registerActivityLifecycleCallbacks(
            object : Application.ActivityLifecycleCallbacks {
                override fun onActivityCreated(
                    activity: Activity,
                    savedInstanceState: Bundle?,
                ) = Unit

                override fun onActivityStarted(activity: Activity) = Unit

                override fun onActivityResumed(activity: Activity) {
                    currentActivity = activity
                }

                override fun onActivityPaused(activity: Activity) {
                    if (currentActivity === activity) {
                        currentActivity = null
                    }
                }

                override fun onActivityStopped(activity: Activity) = Unit

                override fun onActivitySaveInstanceState(
                    activity: Activity,
                    outState: Bundle,
                ) = Unit

                override fun onActivityDestroyed(activity: Activity) {
                    if (currentActivity === activity) {
                        currentActivity = null
                    }
                }
            },
        )
    }

    override suspend fun loadProducts(): List<StoreProduct> = mockProducts

    override suspend fun purchase(productId: ProductId): PurchaseOutcome {
        val decision = awaitDecision(productId = productId)

        return when (decision) {
            MockPurchaseDecision.Cancelled -> PurchaseOutcome.Cancelled

            MockPurchaseDecision.Pending -> {
                delay(MockPendingDelay)
                PurchaseOutcome.Pending
            }

            is MockPurchaseDecision.Failed -> {
                delay(MockFailureDelay)
                PurchaseOutcome.Failed(
                    PurchaseFailure(
                        reason = decision.reason,
                        productId = productId.id,
                        purchaseId = null,
                        orderId = null,
                        invoiceId = null,
                        errorCode = "MOCK_${decision.reason.name}",
                        technicalMessage = "Simulated RuStore ${decision.reason.name} failure",
                    ),
                )
            }

            MockPurchaseDecision.Success -> {
                delay(MockSuccessDelay)
                AppDatabase.premiumStatusDao.save(
                    PremiumStatus(expiresAt = mockExpiresAt(productId)),
                )
                PurchaseOutcome.Success
            }
        }
    }

    private suspend fun awaitDecision(productId: ProductId): MockPurchaseDecision {
        check(pendingDecision == null) { "Mock purchase is already awaiting a decision" }
        val activity = currentActivity
            ?: error("No resumed activity to show the mock purchase dialog")

        val decision = CompletableDeferred<MockPurchaseDecision>()
        pendingDecision = decision
        return try {
            delay(MockDialogShowDelay)
            showPurchaseDialog(activity = activity, productId = productId)
            decision.await()
        } finally {
            clearPendingDecision(decision = decision)
        }
    }

    private fun showPurchaseDialog(
        activity: Activity,
        productId: ProductId,
    ) {
        val labels = arrayOf(
            activity.getString(R.string.mock_purchase_success),
            activity.getString(R.string.mock_purchase_pending),
            activity.getString(R.string.mock_purchase_failed),
            activity.getString(R.string.mock_purchase_cancelled),
        )
        val dialog = AlertDialog.Builder(activity)
            .setTitle(
                activity.getString(
                    R.string.mock_purchase_title,
                    activity.getString(productId.titleResource()),
                ),
            )
            .setItems(labels) { _, which ->
                when (which) {
                    SuccessItemIndex -> resolvePurchase(decision = MockPurchaseDecision.Success)

                    PendingItemIndex -> resolvePurchase(decision = MockPurchaseDecision.Pending)

                    FailedItemIndex -> {
                        pendingDialog?.dismiss()
                        pendingDialog = createFailureReasonDialog(
                            activity = activity,
                            onReason = { reason ->
                                resolvePurchase(
                                    decision = MockPurchaseDecision.Failed(reason = reason),
                                )
                            },
                            onCancel = {
                                resolvePurchase(decision = MockPurchaseDecision.Cancelled)
                            },
                        )
                        pendingDialog?.show()
                    }

                    CancelledItemIndex -> resolvePurchase(decision = MockPurchaseDecision.Cancelled)
                }
            }
            .setOnCancelListener {
                resolvePurchase(decision = MockPurchaseDecision.Cancelled)
            }
            .create()
        pendingDialog = dialog
        dialog.show()
    }

    private fun resolvePurchase(decision: MockPurchaseDecision) {
        val pending = pendingDecision ?: return
        pendingDecision = null
        val dialog = pendingDialog
        pendingDialog = null
        dialog?.dismiss()
        pending.complete(decision)
    }

    private fun clearPendingDecision(decision: CompletableDeferred<MockPurchaseDecision>) {
        if (pendingDecision !== decision) return
        pendingDecision = null
        pendingDialog?.dismiss()
        pendingDialog = null
    }

    override suspend fun restorePurchases(): RestoreOutcome {
        val activity = currentActivity
        if (activity == null) {
            val status = AppDatabase.premiumStatusDao.get().first()
            return if (status != null && status.expiresAt > Clock.System.now()) {
                RestoreOutcome.Success
            } else {
                RestoreOutcome.Failed(
                    reason = RestoreFailureReason.NoPurchases,
                    details = null,
                )
            }
        }

        return when (awaitRestoreDecision(activity = activity)) {
            MockRestoreDecision.Success -> {
                AppDatabase.premiumStatusDao.save(
                    PremiumStatus(expiresAt = Clock.System.now() + 30.days),
                )
                RestoreOutcome.Success
            }

            MockRestoreDecision.NoPurchases -> RestoreOutcome.Failed(
                reason = RestoreFailureReason.NoPurchases,
                details = null,
            )

            MockRestoreDecision.StoreError -> RestoreOutcome.Failed(
                reason = RestoreFailureReason.StoreError,
                details = "Simulated RuStore restore error",
            )
        }
    }

    private suspend fun awaitRestoreDecision(activity: Activity): MockRestoreDecision {
        check(pendingRestoreDecision == null) { "Mock restore is already awaiting a decision" }
        val decision = CompletableDeferred<MockRestoreDecision>()
        pendingRestoreDecision = decision
        return try {
            pendingRestoreDialog = createRestoreDialog(
                activity = activity,
                onDecision = ::resolveRestore,
                onCancel = { resolveRestore(decision = MockRestoreDecision.NoPurchases) },
            )
            pendingRestoreDialog?.show()
            decision.await()
        } finally {
            clearPendingRestoreDecision(decision = decision)
        }
    }

    private fun resolveRestore(decision: MockRestoreDecision) {
        val pending = pendingRestoreDecision ?: return
        pendingRestoreDecision = null
        val dialog = pendingRestoreDialog
        pendingRestoreDialog = null
        dialog?.dismiss()
        pending.complete(decision)
    }

    private fun clearPendingRestoreDecision(decision: CompletableDeferred<MockRestoreDecision>) {
        if (pendingRestoreDecision !== decision) return
        pendingRestoreDecision = null
        pendingRestoreDialog?.dismiss()
        pendingRestoreDialog = null
    }
}

private const val SuccessItemIndex = 0
private const val PendingItemIndex = 1
private const val FailedItemIndex = 2
private const val CancelledItemIndex = 3
private fun premiumStateFlow(status: PremiumStatus?): Flow<PremiumState> = flow {
    val now = Clock.System.now()
    if (status == null || status.expiresAt <= now) {
        emit(PremiumState.NotActive)
    } else {
        emit(PremiumState.Active(status = status))
        val remaining = status.expiresAt - now
        if (remaining.isFinite()) {
            delay(remaining)
            emit(PremiumState.NotActive)
        }
    }
}

private val MockDialogShowDelay = 300.milliseconds
private val MockSuccessDelay = 2.seconds
private val MockFailureDelay = 1.seconds
private val MockPendingDelay = 5.seconds

private fun createFailureReasonDialog(
    activity: Activity,
    onReason: (PurchaseFailureReason) -> Unit,
    onCancel: () -> Unit,
): AlertDialog {
    val reasons = PurchaseFailureReason.entries
    val labels = reasons.map { reason ->
        activity.getString(reason.labelResource())
    }.toTypedArray()
    return AlertDialog.Builder(activity)
        .setTitle(R.string.mock_purchase_failure_title)
        .setItems(labels) { _, which ->
            onReason(reasons[which])
        }
        .setOnCancelListener {
            onCancel()
        }
        .create()
}

private fun createRestoreDialog(
    activity: Activity,
    onDecision: (MockRestoreDecision) -> Unit,
    onCancel: () -> Unit,
): AlertDialog {
    val labels = arrayOf(
        activity.getString(R.string.mock_restore_success),
        activity.getString(R.string.mock_restore_no_purchases),
        activity.getString(R.string.mock_restore_store_error),
    )
    return AlertDialog.Builder(activity)
        .setTitle(R.string.mock_restore_title)
        .setItems(labels) { _, which ->
            onDecision(MockRestoreDecision.entries[which])
        }
        .setOnCancelListener {
            onCancel()
        }
        .create()
}

private fun PurchaseFailureReason.labelResource(): Int = when (this) {
    PurchaseFailureReason.Network -> R.string.mock_purchase_failure_network
    PurchaseFailureReason.PaymentDeclined -> R.string.mock_purchase_failure_declined
    PurchaseFailureReason.Unavailable -> R.string.mock_purchase_failure_unavailable
    PurchaseFailureReason.AlreadyActive -> R.string.mock_purchase_failure_already_active
    PurchaseFailureReason.NoPaymentMethod -> R.string.mock_purchase_failure_no_payment_method
    PurchaseFailureReason.SignInRequired -> R.string.mock_purchase_failure_sign_in
    PurchaseFailureReason.Blocked -> R.string.mock_purchase_failure_blocked
    PurchaseFailureReason.PaymentSystem -> R.string.mock_purchase_failure_payment_system
    PurchaseFailureReason.Unknown -> R.string.mock_purchase_failure_unknown
}

private fun ProductId.titleResource(): Int = when (this) {
    ProductId.Month -> R.string.mock_purchase_product_month
    ProductId.Year -> R.string.mock_purchase_product_year
    ProductId.Lifetime -> R.string.mock_purchase_product_lifetime
}

private fun mockExpiresAt(productId: ProductId): Instant = when (productId) {
    ProductId.Lifetime -> Instant.DISTANT_FUTURE
    ProductId.Month -> Clock.System.now() + 30.days
    ProductId.Year -> Clock.System.now() + 365.days
}

private val mockProducts: List<StoreProduct> = listOf(
    StoreProduct.Subscription(
        id = ProductId.Year,
        priceLabel = "690 ₽",
        priceMinorUnits = 69_000,
        promotion = null,
        trialDays = null,
        monthlyPriceLabel = "58 ₽",
        savingsAmountLabel = "858 ₽",
        introOffer = null,
    ),
    StoreProduct.Subscription(
        id = ProductId.Month,
        priceLabel = "129 ₽",
        priceMinorUnits = 12_900,
        promotion = null,
        trialDays = 3,
        monthlyPriceLabel = null,
        savingsAmountLabel = null,
        introOffer = null,
    ),
    StoreProduct.OneTime(
        id = ProductId.Lifetime,
        priceLabel = "990 ₽",
        priceMinorUnits = 99_000,
        promotion = null,
    ),
)
