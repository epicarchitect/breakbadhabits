package epicarchitect.breakbadhabits.screens.root

import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.uuid.Uuid

class RootDeepLinkTest {

    private val habitId = Uuid.random()

    @Test
    fun missingHabitDeepLinkOpensDashboardInsteadOfDetails() {
        assertNull(
            deepLinkTarget(
                deepLink = RootRoute.HabitDetails(habitId),
                habitExists = false,
            ),
        )
    }

    @Test
    fun existingHabitDeepLinkOpensDetails() {
        assertEquals(
            expected = RootRoute.HabitDetails(habitId),
            actual = deepLinkTarget(
                deepLink = RootRoute.HabitDetails(habitId),
                habitExists = true,
            ),
        )
    }

    @Test
    fun otherDeepLinksAreNotAffected() {
        assertEquals(
            expected = RootRoute.Paywall,
            actual = deepLinkTarget(
                deepLink = RootRoute.Paywall,
                habitExists = false,
            ),
        )
    }

    @Test
    fun missingHabitDeepLinkClearsNestedScreensToDashboard() {
        val navBackStack = NavBackStack<NavKey>(
            RootRoute.Dashboard,
            RootRoute.Settings,
            RootRoute.HabitDetails(habitId),
        )

        applyDeepLinkTarget(
            navBackStack = navBackStack,
            target = null,
        )

        assertEquals(
            expected = listOf(RootRoute.Dashboard),
            actual = navBackStack.toList(),
        )
    }

    @Test
    fun existingHabitDeepLinkPushesDetails() {
        val navBackStack = NavBackStack<NavKey>(RootRoute.Dashboard)

        applyDeepLinkTarget(
            navBackStack = navBackStack,
            target = RootRoute.HabitDetails(habitId),
        )

        assertEquals(
            expected = listOf(RootRoute.Dashboard, RootRoute.HabitDetails(habitId)),
            actual = navBackStack.toList(),
        )
    }

    @Test
    fun otherDeepLinkIsPushed() {
        val navBackStack = NavBackStack<NavKey>(RootRoute.Dashboard)

        applyDeepLinkTarget(
            navBackStack = navBackStack,
            target = RootRoute.Paywall,
        )

        assertEquals(
            expected = listOf(RootRoute.Dashboard, RootRoute.Paywall),
            actual = navBackStack.toList(),
        )
    }
}
