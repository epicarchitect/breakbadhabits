package epicarchitect.breakbadhabits.appupdate

import kotlinx.coroutines.flow.StateFlow

interface AppUpdateHandler {
    val updateAvailable: StateFlow<Boolean>

    fun requestUpdate()
}
