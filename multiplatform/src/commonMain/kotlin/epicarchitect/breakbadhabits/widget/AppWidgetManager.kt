package epicarchitect.breakbadhabits.widget

import kotlinx.coroutines.flow.StateFlow

interface AppWidgetManager {
    val isRequestPinAppWidgetSupported: StateFlow<Boolean>

    fun refresh()

    fun requestPinHabitsWidget()
}
