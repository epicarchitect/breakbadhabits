package epicarchitect.breakbadhabits.premium

import android.content.Intent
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
        } catch (_: Throwable) {
        }
    }
}
