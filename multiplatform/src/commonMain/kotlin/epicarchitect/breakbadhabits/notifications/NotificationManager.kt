package epicarchitect.breakbadhabits.notifications

import kotlinx.coroutines.flow.StateFlow

interface NotificationManager {
    val canPostNotifications: StateFlow<Boolean>

    suspend fun askPostNotifications()

    suspend fun openNotificationSettings()

    suspend fun schedule(request: NotificationRequest)

    suspend fun cancel(ids: List<Int>)

    suspend fun cancelDelivered(ids: List<Int>)
}
