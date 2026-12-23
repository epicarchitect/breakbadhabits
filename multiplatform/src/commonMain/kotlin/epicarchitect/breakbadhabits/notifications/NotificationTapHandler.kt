package epicarchitect.breakbadhabits.notifications

import epicarchitect.breakbadhabits.infrastructure.DeepLinkChannel
import epicarchitect.breakbadhabits.screens.habits.details.parseHabitDetailsDeepLink

fun handleNotificationTap(habitId: String) {
    parseHabitDetailsDeepLink(habitId)?.let(DeepLinkChannel::trySend)
}
