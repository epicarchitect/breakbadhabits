package epicarchitect.breakbadhabits.widget

import kotlinx.coroutines.flow.StateFlow
import kotlin.uuid.Uuid

interface AppWidgetManager {
    val isAvailable: StateFlow<Boolean>

    fun requestPin(habitIds: List<Uuid>)
}
