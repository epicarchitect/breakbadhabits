package epicarchitect.breakbadhabits.premium

import ru.rustore.sdk.pay.callback.PurchaseEventListener
import ru.rustore.sdk.pay.model.InvoiceId
import ru.rustore.sdk.pay.model.PurchaseId

internal class PurchaseCancellationTracker : PurchaseEventListener {
    @Volatile
    var cancelled = false

    override fun onPurchaseCancelled(
        purchaseId: PurchaseId?,
        invoiceId: InvoiceId?,
    ) {
        cancelled = true
    }

    override fun onPurchaseCreated(
        purchaseId: PurchaseId,
        invoiceId: InvoiceId,
    ) = Unit

    override fun onPaymentStarted(
        purchaseId: PurchaseId,
        invoiceId: InvoiceId,
    ) = Unit

    override fun onPaymentCompleted(
        purchaseId: PurchaseId,
        invoiceId: InvoiceId,
    ) = Unit

    override fun onPaymentFailed(
        purchaseId: PurchaseId?,
        invoiceId: InvoiceId?,
    ) = Unit
}
