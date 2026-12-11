package epicarchitect.breakbadhabits.screens.settings

import epicarchitect.breakbadhabits.database.InstantConverter
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Instant

class PremiumLifetimeTest {

    @Test
    fun lifetimeSurvivesDatabaseRoundTrip() {
        val converter = InstantConverter()
        val restored = converter.epochSecondsToInstant(
            converter.instantToEpochSeconds(Instant.DISTANT_FUTURE),
        )

        assertTrue(actual = restored.isLifetimePurchase())
    }

    @Test
    fun ordinarySubscriptionIsNotLifetime() {
        assertFalse(actual = Instant.parse("2027-01-10T00:00:00Z").isLifetimePurchase())
    }
}
