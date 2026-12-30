package epicarchitect.breakbadhabits.widget

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

object UnavailableAppWidgetManager : AppWidgetManager {
    override val isRequestPinAppWidgetSupported: StateFlow<Boolean> = MutableStateFlow(false)

    override fun requestPinHabitsWidget() = Unit

    override fun refresh() = Unit
}
