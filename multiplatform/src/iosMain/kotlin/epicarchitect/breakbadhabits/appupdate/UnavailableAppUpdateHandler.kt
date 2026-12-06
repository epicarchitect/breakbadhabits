package epicarchitect.breakbadhabits.appupdate

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

object UnavailableAppUpdateHandler : AppUpdateHandler {
    override val updateAvailable: StateFlow<Boolean> = MutableStateFlow(false)

    override fun requestUpdate() = Unit
}
