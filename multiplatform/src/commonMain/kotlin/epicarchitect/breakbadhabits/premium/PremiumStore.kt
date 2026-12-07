package epicarchitect.breakbadhabits.premium

import kotlinx.coroutines.flow.StateFlow

interface PremiumStore {
    val purchasesAvailable: Boolean
    val premiumState: StateFlow<PremiumState>

    suspend fun loadProducts(): List<PremiumProduct>
    suspend fun purchase(productId: PremiumProductId): PurchaseOutcome
    suspend fun restorePurchases(): RestoreOutcome
}

sealed interface PurchaseOutcome {
    data object Success : PurchaseOutcome
    data object Cancelled : PurchaseOutcome
    data object Pending : PurchaseOutcome
    data class Failed(val failure: PurchaseFailure) : PurchaseOutcome
}

data class PurchaseFailure(
    val reason: PurchaseFailureReason,
    val productId: String?,
    val purchaseId: String?,
    val orderId: String?,
    val invoiceId: String?,
    val errorCode: String?,
    val technicalMessage: String?,
)

enum class PurchaseFailureReason {
    Network,
    PaymentDeclined,
    Unavailable,
    AlreadyActive,
    NoPaymentMethod,
    SignInRequired,
    Blocked,
    PaymentSystem,
    Unknown,
}

sealed interface RestoreOutcome {
    data object Success : RestoreOutcome
    data class Failed(
        val reason: RestoreFailureReason,
        val details: String?,
    ) : RestoreOutcome
}

enum class RestoreFailureReason {
    NoPurchases,
    StoreError,
}
