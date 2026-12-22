package epicarchitect.breakbadhabits.premium

import android.content.Intent
import epicarchitect.breakbadhabits.infrastructure.AnalyticsOperator
import ru.rustore.sdk.pay.RuStorePayClient
import ru.rustore.sdk.pay.model.SdkTheme

object PurchasePlatform {
    fun create(): PremiumStore = RuStorePremiumStore()

    fun handlePayIntent(intent: Intent?) {
        intent ?: return
        try {
            RuStorePayClient.instance
                .getIntentInteractor()
                .proceedIntent(intent = intent, sdkTheme = SdkTheme.DARK)
        } catch (exception: Exception) {
            AnalyticsOperator.logError(exception)
        }
    }
}
