package epicarchitect.breakbadhabits.screens.premium

import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import epicarchitect.breakbadhabits.infrastructure.PremiumStore
import epicarchitect.breakbadhabits.premium.PremiumStore
import epicarchitect.breakbadhabits.premium.ProductId
import epicarchitect.breakbadhabits.premium.PurchaseFailure
import epicarchitect.breakbadhabits.premium.PurchaseFailureReason
import epicarchitect.breakbadhabits.premium.PurchaseOutcome
import epicarchitect.breakbadhabits.premium.RestoreFailureReason
import epicarchitect.breakbadhabits.premium.RestoreOutcome
import epicarchitect.breakbadhabits.premium.StoreProduct
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

sealed interface PaywallProductsState {
    data object Loading : PaywallProductsState
    data class Loaded(val products: List<StoreProduct>) : PaywallProductsState

    data object Error : PaywallProductsState
}

sealed interface PaywallActionState {
    data object Idle : PaywallActionState
    data object Purchasing : PaywallActionState
    data object Confirmed : PaywallActionState
    data object Pending : PaywallActionState
    data class Failed(val failure: PurchaseFailure) : PaywallActionState
}

class PaywallScreenState(
    private val premiumStore: PremiumStore,
    private val coroutineScope: CoroutineScope,
    initialProductsState: PaywallProductsState,
) {
    var productsState by mutableStateOf(initialProductsState)
        private set
    var selectedProductId by mutableStateOf(ProductId.Year)
        private set
    val purchasesAvailable: Boolean
        get() = premiumStore.purchasesAvailable
    var actionState by mutableStateOf<PaywallActionState>(PaywallActionState.Idle)
        private set
    var restoreOutcome by mutableStateOf<RestoreOutcome?>(null)
        private set
    var restoreInProgress by mutableStateOf(false)
        private set
    var restoreFlowActive by mutableStateOf(false)
        private set

    fun loadProducts() {
        productsState = PaywallProductsState.Loading
        coroutineScope.launch {
            productsState = try {
                val products = premiumStore.loadProducts()
                if (products.isEmpty()) {
                    PaywallProductsState.Error
                } else {
                    if (products.none { it.id == selectedProductId }) {
                        selectedProductId = products.first().id
                    }
                    PaywallProductsState.Loaded(products)
                }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Throwable) {
                PaywallProductsState.Error
            }
        }
    }

    fun selectProduct(productId: ProductId) {
        selectedProductId = productId
    }

    fun restorePurchases() {
        if (!purchasesAvailable || restoreInProgress || actionState.isInProgress()) return
        restoreFlowActive = true
        restoreInProgress = true
        coroutineScope.launch {
            val outcome = try {
                premiumStore.restorePurchases()
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (exception: Exception) {
                RestoreOutcome.Failed(
                    reason = RestoreFailureReason.StoreError,
                    details = exception.message,
                )
            }
            restoreInProgress = false
            restoreOutcome = outcome
        }
    }

    fun dismissRestoreOutcome() {
        restoreOutcome = null
        restoreFlowActive = false
    }

    fun dismissPurchaseError() {
        if (actionState is PaywallActionState.Failed) {
            actionState = PaywallActionState.Idle
        }
    }

    fun dismissPurchaseDialog() {
        if (actionState is PaywallActionState.Pending || actionState is PaywallActionState.Confirmed) {
            actionState = PaywallActionState.Idle
        }
    }

    fun purchase() {
        if (!purchasesAvailable ||
            restoreInProgress ||
            actionState.isInProgress()
        ) {
            return
        }
        val productId = selectedProductId
        actionState = PaywallActionState.Purchasing
        coroutineScope.launch {
            val outcome = try {
                premiumStore.purchase(productId)
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (exception: Exception) {
                PurchaseOutcome.Failed(
                    PurchaseFailure(
                        reason = PurchaseFailureReason.Unknown,
                        productId = productId.id,
                        purchaseId = null,
                        orderId = null,
                        invoiceId = null,
                        errorCode = null,
                        technicalMessage = exception.message,
                    ),
                )
            }
            actionState = when (outcome) {
                PurchaseOutcome.Success -> PaywallActionState.Confirmed
                PurchaseOutcome.Cancelled -> PaywallActionState.Idle
                PurchaseOutcome.Pending -> PaywallActionState.Pending
                is PurchaseOutcome.Failed -> PaywallActionState.Failed(outcome.failure)
            }
        }
    }
}

@Composable
fun rememberPaywallScreenState(): PaywallScreenState {
    val coroutineScope = rememberCoroutineScope()
    val state = remember {
        PaywallScreenState(
            premiumStore = PremiumStore,
            coroutineScope = coroutineScope,
            initialProductsState = PaywallProductsState.Loading,
        )
    }
    SideEffect(state) {
        if (PremiumStore.purchasesAvailable &&
            state.productsState !is PaywallProductsState.Loaded
        ) {
            state.loadProducts()
        }
    }
    return state
}
