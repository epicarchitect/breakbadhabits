package epicarchitect.breakbadhabits.screens.root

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
}
