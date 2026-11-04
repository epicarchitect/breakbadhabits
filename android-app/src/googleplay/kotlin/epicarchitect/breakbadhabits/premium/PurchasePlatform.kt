package epicarchitect.breakbadhabits.premium

import android.content.Intent

object PurchasePlatform {
    fun create(): PremiumStore = UnavailablePremiumStore

    fun handlePayIntent(intent: Intent?) = Unit
}
