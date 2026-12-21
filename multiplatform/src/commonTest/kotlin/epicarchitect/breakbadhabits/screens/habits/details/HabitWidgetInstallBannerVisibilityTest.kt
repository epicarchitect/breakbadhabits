package epicarchitect.breakbadhabits.screens.habits.details

import epicarchitect.breakbadhabits.database.HabitWidget
import epicarchitect.breakbadhabits.database.PremiumStatus
import epicarchitect.breakbadhabits.premium.PremiumState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlin.uuid.Uuid

class HabitWidgetInstallBannerVisibilityTest {

    private val activePremiumStatus = PremiumStatus(
        expiresAt = Instant.DISTANT_FUTURE,
    )
    private val habitId = Uuid.random()
    private val otherHabitId = Uuid.random()

    @Test
    fun visibilityWaitsForLoadedState() {
        assertEquals(
            expected = null,
            actual = habitWidgetInstallBannerVisible(
                widgetAvailable = true,
                premiumState = PremiumState.Loading,
                dismissed = false,
                widgets = emptyList(),
                habitId = habitId,
            ),
        )
        assertEquals(
            expected = null,
            actual = habitWidgetInstallBannerVisible(
                widgetAvailable = true,
                premiumState = PremiumState.NotActive,
                dismissed = null,
                widgets = emptyList(),
                habitId = habitId,
            ),
        )
        assertEquals(
            expected = null,
            actual = habitWidgetInstallBannerVisible(
                widgetAvailable = true,
                premiumState = PremiumState.NotActive,
                dismissed = false,
                widgets = null,
                habitId = habitId,
            ),
        )
    }

    @Test
    fun hiddenWhenWidgetsAreUnavailable() {
        assertFalse(
            actual = habitWidgetInstallBannerVisible(
                widgetAvailable = false,
                premiumState = PremiumState.Active(status = activePremiumStatus),
                dismissed = false,
                widgets = emptyList(),
                habitId = habitId,
            )!!,
        )
    }

    @Test
    fun hiddenWhenDismissedForHabit() {
        assertFalse(
            actual = habitWidgetInstallBannerVisible(
                widgetAvailable = true,
                premiumState = PremiumState.Active(status = activePremiumStatus),
                dismissed = true,
                widgets = emptyList(),
                habitId = habitId,
            )!!,
        )
    }

    @Test
    fun hiddenWhenAnyWidgetAlreadyContainsHabit() {
        assertFalse(
            actual = habitWidgetInstallBannerVisible(
                widgetAvailable = true,
                premiumState = PremiumState.Active(status = activePremiumStatus),
                dismissed = false,
                widgets = listOf(
                    HabitWidget(
                        id = 0,
                        systemId = 1,
                        habitIds = listOf(otherHabitId, habitId),
                    ),
                ),
                habitId = habitId,
            )!!,
        )
    }

    @Test
    fun shownWhenHabitIsAvailableAndNotConfigured() {
        val widgets = listOf(
            HabitWidget(
                id = 0,
                systemId = 1,
                habitIds = listOf(otherHabitId),
            ),
        )
        assertTrue(
            actual = habitWidgetInstallBannerVisible(
                widgetAvailable = true,
                premiumState = PremiumState.NotActive,
                dismissed = false,
                widgets = widgets,
                habitId = habitId,
            )!!,
        )
        assertTrue(
            actual = habitWidgetInstallBannerVisible(
                widgetAvailable = true,
                premiumState = PremiumState.Active(status = activePremiumStatus),
                dismissed = false,
                widgets = widgets,
                habitId = habitId,
            )!!,
        )
    }
}
