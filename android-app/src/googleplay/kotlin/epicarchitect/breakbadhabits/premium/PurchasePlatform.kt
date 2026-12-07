package epicarchitect.breakbadhabits.premium

import android.content.Intent

object PurchasePlatform {
    fun create(): PremiumStore = UnavailablePremiumStore

    @Suppress("UnusedParameter")
    fun handlePayIntent(intent: Intent?) = Unit
}
