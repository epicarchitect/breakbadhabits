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
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

enum class MockPurchaseDecision {
    Success,
    Pending,
    Failed,
    Cancelled,
}

class MockPremiumStore(
    application: Application,
) : PremiumStore {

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
        initialValue = PremiumState.Loading,
    )

    private var currentActivity: Activity? = null
    private var pendingDecision: CompletableDeferred<MockPurchaseDecision>? = null
    private var pendingDialog: AlertDialog? = null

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

            MockPurchaseDecision.Pending -> PurchaseOutcome.Pending

            MockPurchaseDecision.Failed -> PurchaseOutcome.Failed(
                PurchaseFailure(
                    reason = PurchaseFailureReason.PaymentDeclined,
                    productId = productId.id,
                    purchaseId = null,
                    orderId = null,
                    invoiceId = null,
                    errorCode = "MOCK_PAYMENT_DECLINED",
                    technicalMessage = "Simulated RuStore payment failure",
                ),
            )

            MockPurchaseDecision.Success -> {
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
        showPurchaseDialog(activity = activity, productId = productId)

        return try {
            decision.await()
        } finally {
            clearPendingDecision(decision = decision)
        }
    }

    private fun showPurchaseDialog(
        activity: Activity,
        productId: ProductId,
    ) {
        val labels = MockPurchaseDecision.entries.map { decision ->
            activity.getString(decision.labelResource())
        }.toTypedArray()
        val dialog = AlertDialog.Builder(activity)
            .setTitle(
                activity.getString(
                    R.string.mock_purchase_title,
                    activity.getString(productId.titleResource()),
                ),
            )
            .setItems(labels) { _, which ->
                resolvePurchase(decision = MockPurchaseDecision.entries[which])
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
}

private fun MockPurchaseDecision.labelResource(): Int = when (this) {
    MockPurchaseDecision.Success -> R.string.mock_purchase_success
    MockPurchaseDecision.Pending -> R.string.mock_purchase_pending
    MockPurchaseDecision.Failed -> R.string.mock_purchase_failed
    MockPurchaseDecision.Cancelled -> R.string.mock_purchase_cancelled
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
