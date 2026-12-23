package epicarchitect.breakbadhabits.notifications

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

object NotificationPermissionState {
    private val state = MutableStateFlow(false)

    val canPostNotifications: StateFlow<Boolean> = state

    fun update(canPost: Boolean) {
        state.value = canPost
    }
}
