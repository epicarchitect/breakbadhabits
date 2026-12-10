package epicarchitect.breakbadhabits.screens.habits.details

import epicarchitect.breakbadhabits.premium.PremiumState
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class HabitDetailsContentReadyTest {

    @Test
    fun contentWaitsForPremiumState() {
        assertFalse(
            habitDetailsContentReady(
                premiumState = PremiumState.Loading,
                riskMapCanBeShown = true,
                histogramCanBeShown = true,
            ),
        )
    }

    @Test
    fun contentWaitsForOfferVisibility() {
        assertFalse(
            habitDetailsContentReady(
                premiumState = PremiumState.NotActive,
                riskMapCanBeShown = null,
                histogramCanBeShown = true,
            ),
        )
        assertFalse(
            habitDetailsContentReady(
                premiumState = PremiumState.NotActive,
                riskMapCanBeShown = true,
                histogramCanBeShown = null,
            ),
        )
    }

    @Test
    fun contentIsReadyWhenAllVisibilityStateIsLoaded() {
        assertTrue(
            habitDetailsContentReady(
                premiumState = PremiumState.NotActive,
                riskMapCanBeShown = true,
                histogramCanBeShown = true,
            ),
        )
        assertTrue(
            habitDetailsContentReady(
                premiumState = PremiumState.Active,
                riskMapCanBeShown = false,
                histogramCanBeShown = false,
            ),
        )
    }
}
