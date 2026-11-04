package epicarchitect.breakbadhabits.premium

import kotlinx.coroutines.flow.MutableStateFlow

object UnavailablePremiumStore : PremiumStore {
    override val purchasesAvailable = false
    override val premiumState = MutableStateFlow<PremiumState>(PremiumState.NotActive)

    override suspend fun loadProducts(): List<PremiumProduct> = emptyList()

    override suspend fun purchase(productId: PremiumProductId): PurchaseOutcome =
        PurchaseOutcome.Failed(
            PurchaseFailure(
                reason = PurchaseFailureReason.Unavailable,
                productId = productId.id,
                purchaseId = null,
                orderId = null,
                invoiceId = null,
                errorCode = null,
                technicalMessage = null
            )
        )

    override suspend fun restorePurchases(): RestoreOutcome =
        RestoreOutcome.Failed(
            reason = RestoreFailureReason.StoreError,
            details = null
        )
}
