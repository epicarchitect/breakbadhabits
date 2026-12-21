package epicarchitect.breakbadhabits.qa

import android.app.Application
import android.app.Instrumentation
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.util.Log
import epicarchitect.breakbadhabits.MainActivity
import epicarchitect.breakbadhabits.database.PremiumStatus
import epicarchitect.breakbadhabits.infrastructure.AppDatabase
import epicarchitect.breakbadhabits.infrastructure.PremiumStore
import epicarchitect.breakbadhabits.premium.PremiumState
import epicarchitect.breakbadhabits.premium.ProductId
import epicarchitect.breakbadhabits.premium.PurchaseFailure
import epicarchitect.breakbadhabits.premium.PurchaseFailureReason
import epicarchitect.breakbadhabits.premium.PurchaseOutcome
import epicarchitect.breakbadhabits.premium.RestoreFailureReason
import epicarchitect.breakbadhabits.premium.RestoreOutcome
import epicarchitect.breakbadhabits.premium.StoreProduct
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.runBlocking
import java.io.File
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlin.time.Clock
import kotlin.time.Instant

class QaPremiumInstrumentation : Instrumentation() {
    private var initialState = "preserve"
    private var purchaseOutcome = "success"
    private val ready = CountDownLatch(1)

    override fun onCreate(arguments: Bundle?) {
        super.onCreate(arguments)
        initialState = arguments?.getString("premiumState") ?: "preserve"
        purchaseOutcome = arguments?.getString("purchaseOutcome") ?: "success"
        Log.i("QaPremium", "instrumentation created")
        start()
    }

    override fun callApplicationOnCreate(app: Application) {
        super.callApplicationOnCreate(app)
        Log.i("QaPremium", "application created state=$initialState outcome=$purchaseOutcome")
        runBlocking {
            when (initialState) {
                "active" -> AppDatabase.premiumStatusDao.save(
                    PremiumStatus(expiresAt = Instant.DISTANT_FUTURE)
                )
                "free" -> AppDatabase.premiumStatusDao.clear()
                "preserve" -> Unit
                else -> error("Unknown premiumState: $initialState")
            }
        }
        File(app.filesDir, "qa-premium-purchase").writeText(purchaseOutcome)
        PremiumStore = QaPremiumStore(
            context = app,
            defaultOutcome = purchaseOutcome,
        )
        Log.i("QaPremium", "store replaced")
        ready.countDown()
    }

    override fun onStart() {
        check(ready.await(30, TimeUnit.SECONDS)) { "Application initialization timed out" }
        Log.i("QaPremium", "launching activity")
        val intent = Intent(targetContext, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        }
        startActivitySync(intent)
        Log.i("QaPremium", "activity launched")
        while (true) {
            Thread.sleep(1000)
        }
    }
}

private class QaPremiumStore(
    private val context: Context,
    private val defaultOutcome: String,
) : epicarchitect.breakbadhabits.premium.PremiumStore {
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

    override suspend fun loadProducts(): List<StoreProduct> = listOf(
        StoreProduct.Subscription(
            id = ProductId.Year,
            priceLabel = "2 990 ₽",
            priceMinorUnits = 299_000,
            promotion = null,
            trialDays = null,
            monthlyPriceLabel = "249 ₽",
            savingsAmountLabel = "2 890 ₽",
            introOffer = null,
        ),
        StoreProduct.Subscription(
            id = ProductId.Month,
            priceLabel = "490 ₽",
            priceMinorUnits = 49_000,
            promotion = null,
            trialDays = 3,
            monthlyPriceLabel = null,
            savingsAmountLabel = null,
            introOffer = null,
        ),
        StoreProduct.OneTime(
            id = ProductId.Lifetime,
            priceLabel = "5 990 ₽",
            priceMinorUnits = 599_000,
            promotion = null,
        ),
    )

    override suspend fun purchase(productId: ProductId): PurchaseOutcome {
        delay(500)
        return when (val outcome = requestedOutcome()) {
            "success" -> {
                AppDatabase.premiumStatusDao.save(
                    PremiumStatus(expiresAt = Instant.DISTANT_FUTURE)
                )
                PurchaseOutcome.Success
            }
            "cancelled" -> PurchaseOutcome.Cancelled
            "pending" -> PurchaseOutcome.Pending
            "failed" -> PurchaseOutcome.Failed(
                PurchaseFailure(
                    reason = PurchaseFailureReason.Network,
                    productId = productId.id,
                    purchaseId = null,
                    orderId = null,
                    invoiceId = null,
                    errorCode = "QA_NETWORK",
                    technicalMessage = "Simulated network failure",
                )
            )
            else -> error("Unknown purchase outcome: $outcome")
        }
    }

    override suspend fun restorePurchases(): RestoreOutcome {
        delay(500)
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

    private fun requestedOutcome(): String {
        val file = File(context.filesDir, "qa-premium-purchase")
        return if (file.isFile) file.readText().trim() else defaultOutcome
    }
}
