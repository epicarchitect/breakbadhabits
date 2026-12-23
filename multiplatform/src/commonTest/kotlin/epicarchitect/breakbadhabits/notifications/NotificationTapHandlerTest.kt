package epicarchitect.breakbadhabits.notifications

import epicarchitect.breakbadhabits.infrastructure.DeepLinkChannel
import epicarchitect.breakbadhabits.screens.root.RootRoute
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.uuid.Uuid

class NotificationTapHandlerTest {

    @Test
    fun validHabitIdOpensHabitDetails() {
        val habitId = Uuid.random()

        handleNotificationTap(habitId.toString())

        val route = assertIs<RootRoute.HabitDetails>(DeepLinkChannel.tryReceive().getOrNull())
        assertEquals(expected = habitId, actual = route.habitId)
    }

    @Test
    fun invalidHabitIdIsIgnored() {
        handleNotificationTap("not-a-habit-id")

        assertNull(DeepLinkChannel.tryReceive().getOrNull())
    }
}
