package epicarchitect.breakbadhabits.screens.premium

import epicarchitect.breakbadhabits.premium.PremiumProduct
import epicarchitect.breakbadhabits.premium.PremiumProductId
import epicarchitect.breakbadhabits.premium.PremiumState
import epicarchitect.breakbadhabits.premium.PremiumStore
import epicarchitect.breakbadhabits.premium.PurchaseFailure
import epicarchitect.breakbadhabits.premium.PurchaseFailureReason
import epicarchitect.breakbadhabits.premium.PurchaseOutcome
import epicarchitect.breakbadhabits.premium.RestoreOutcome
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PaywallScreenStateTest {

    @Test
    fun secondPurchaseTapIsIgnoredWhileFirstIsRunning() {
        val gate = CompletableDeferred<Unit>()
        val monetization = FakePremiumStore(
            onPurchase = {
                gate.await()
                PurchaseOutcome.Success
            },
            onRestore = { RestoreOutcome.Success },
        )
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        val state = PaywallScreenState(
            premiumStore = monetization,
            coroutineScope = scope,
            initialProductsState = PaywallProductsState.Loading,
        )

        state.purchase()
        state.purchase()

        assertEquals(expected = 1, actual = monetization.purchaseCalls)

        gate.complete(Unit)
        assertEquals(expected = PaywallActionState.Idle, actual = state.actionState)
        scope.cancel()
    }

    @Test
    fun unexpectedPurchaseExceptionBecomesVisibleFailure() {
        val monetization = FakePremiumStore(
            onPurchase = { throw IllegalStateException("broken store") },
            onRestore = { RestoreOutcome.Success },
        )
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        val state = PaywallScreenState(
            premiumStore = monetization,
            coroutineScope = scope,
            initialProductsState = PaywallProductsState.Loading,
        )

        state.purchase()

        val failure = state.actionState as PaywallActionState.Failed
        assertEquals(expected = PurchaseFailureReason.Unknown, actual = failure.failure.reason)
        assertEquals(expected = "broken store", actual = failure.failure.technicalMessage)
        scope.cancel()
    }

    @Test
    fun applicationNotFoundIsNotHiddenAsIdle() {
        val monetization = FakePremiumStore(
            onPurchase = {
                PurchaseOutcome.Failed(
                    PurchaseFailure(
                        reason = PurchaseFailureReason.Unavailable,
                        productId = null,
                        purchaseId = null,
                        orderId = null,
                        invoiceId = null,
                        errorCode = "4000002",
                        technicalMessage = null,
                    ),
                )
            },
            onRestore = { RestoreOutcome.Success },
        )
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        val state = PaywallScreenState(
            premiumStore = monetization,
            coroutineScope = scope,
            initialProductsState = PaywallProductsState.Loading,
        )

        state.purchase()

        assertTrue(state.actionState is PaywallActionState.Failed)
        scope.cancel()
    }

    @Test
    fun restoreIsIgnoredWhilePurchaseIsRunning() {
        val gate = CompletableDeferred<Unit>()
        val monetization = FakePremiumStore(
            onPurchase = {
                gate.await()
                PurchaseOutcome.Success
            },
            onRestore = { RestoreOutcome.Success },
        )
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        val state = PaywallScreenState(
            premiumStore = monetization,
            coroutineScope = scope,
            initialProductsState = PaywallProductsState.Loading,
        )

        state.purchase()
        state.restorePurchases()

        assertFalse(state.restoreInProgress)
        gate.complete(Unit)
        scope.cancel()
    }

    @Test
    fun purchaseIsIgnoredWhileRestoreIsRunning() {
        val gate = CompletableDeferred<Unit>()
        val monetization = FakePremiumStore(
            onPurchase = { PurchaseOutcome.Success },
            onRestore = {
                gate.await()
                RestoreOutcome.Success
            },
        )
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        val state = PaywallScreenState(
            premiumStore = monetization,
            coroutineScope = scope,
            initialProductsState = PaywallProductsState.Loading,
        )

        state.restorePurchases()
        state.purchase()

        assertTrue(state.restoreInProgress)
        assertEquals(expected = 0, actual = monetization.purchaseCalls)
        gate.complete(Unit)
        scope.cancel()
    }

    private class FakePremiumStore(
        private val onPurchase: suspend () -> PurchaseOutcome,
        private val onRestore: suspend () -> RestoreOutcome,
    ) : PremiumStore {
        var purchaseCalls = 0

        override val purchasesAvailable = true
        override val premiumState = MutableStateFlow<PremiumState>(PremiumState.NotActive)

        override suspend fun loadProducts(): List<PremiumProduct> = emptyList()

        override suspend fun purchase(productId: PremiumProductId): PurchaseOutcome {
            purchaseCalls++
            return onPurchase()
        }

        override suspend fun restorePurchases(): RestoreOutcome = onRestore()
    }
}
