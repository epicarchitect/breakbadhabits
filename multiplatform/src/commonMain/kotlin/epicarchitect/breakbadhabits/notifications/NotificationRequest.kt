package epicarchitect.breakbadhabits.notifications

import kotlinx.datetime.LocalDateTime

data class NotificationRequest(
    val id: Int,
    val notificationId: Int,
    val habitId: String,
    val title: String,
    val body: String,
    val dateTime: LocalDateTime,
)
