package epicarchitect.breakbadhabits.widget

import kotlinx.coroutines.flow.StateFlow
import kotlin.uuid.Uuid

interface AppWidgetManager {
    val isRequestPinAppWidgetSupported: StateFlow<Boolean>

    fun refresh()

    fun requestPin(habitIds: List<Uuid>)
}
