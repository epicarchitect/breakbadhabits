package epicarchitect.breakbadhabits.premium

import android.content.Intent
import epicarchitect.breakbadhabits.infrastructure.Application

object PurchasePlatform {
    fun create(): PremiumStore = MockPremiumStore(application = Application)

    @Suppress("UnusedParameter")
    fun handlePayIntent(intent: Intent?) = Unit
}
