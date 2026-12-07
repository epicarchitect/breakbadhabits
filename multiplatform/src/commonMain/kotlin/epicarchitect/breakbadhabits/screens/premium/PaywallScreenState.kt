package epicarchitect.breakbadhabits.screens.premium

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import epicarchitect.breakbadhabits.premium.PremiumProduct
import epicarchitect.breakbadhabits.premium.PremiumProductId
import epicarchitect.breakbadhabits.premium.PremiumStore
import epicarchitect.breakbadhabits.premium.PurchaseFailure
import epicarchitect.breakbadhabits.premium.PurchaseFailureReason
import epicarchitect.breakbadhabits.premium.PurchaseOutcome
import epicarchitect.breakbadhabits.premium.RestoreFailureReason
import epicarchitect.breakbadhabits.premium.RestoreOutcome
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import epicarchitect.breakbadhabits.infrastructure.premiumStore as PremiumStoreHolder

sealed interface PaywallProductsState {
    data object Loading : PaywallProductsState
    data class Loaded(val products: List<PremiumProduct>) : PaywallProductsState

    data object Error : PaywallProductsState
}

sealed interface PaywallActionState {
    data object Idle : PaywallActionState
    data object Purchasing : PaywallActionState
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
    var selectedProductId by mutableStateOf(PremiumProductId.Year)
        private set
    val purchasesAvailable: Boolean
        get() = premiumStore.purchasesAvailable
    var actionState by mutableStateOf<PaywallActionState>(PaywallActionState.Idle)
        private set
    var purchasePendingDialogVisible by mutableStateOf(false)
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

    fun selectProduct(productId: PremiumProductId) {
        selectedProductId = productId
    }

    @Suppress("TooGenericExceptionCaught")
    fun restorePurchases() {
        if (!purchasesAvailable || restoreInProgress || actionState is PaywallActionState.Purchasing) return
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

    fun dismissPurchasePending() {
        purchasePendingDialogVisible = false
    }

    @Suppress("TooGenericExceptionCaught")
    fun purchase() {
        if (!purchasesAvailable ||
            restoreInProgress ||
            actionState is PaywallActionState.Purchasing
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
                PurchaseOutcome.Success -> PaywallActionState.Idle

                PurchaseOutcome.Cancelled -> PaywallActionState.Idle

                PurchaseOutcome.Pending -> {
                    purchasePendingDialogVisible = true
                    PaywallActionState.Pending
                }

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
            premiumStore = PremiumStoreHolder,
            coroutineScope = coroutineScope,
            initialProductsState = PaywallProductsState.Loading,
        )
    }
    LaunchedEffect(state) {
        if (PremiumStoreHolder.purchasesAvailable &&
            state.productsState !is PaywallProductsState.Loaded
        ) {
            state.loadProducts()
        }
    }
    return state
}
