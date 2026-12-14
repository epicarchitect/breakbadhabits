package epicarchitect.breakbadhabits.widget

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlin.uuid.Uuid

object UnavailableAppWidgetManager : AppWidgetManager {
    override val isAvailable: StateFlow<Boolean> = MutableStateFlow(false)

    override fun requestPin(habitIds: List<Uuid>) = throw IllegalStateException("Widgets are not supported")

    override fun refresh() = Unit
}
