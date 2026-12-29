package epicarchitect.breakbadhabits.widget

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlin.uuid.Uuid

object UnavailableAppWidgetManager : AppWidgetManager {
    override val isRequestPinAppWidgetSupported: StateFlow<Boolean> = MutableStateFlow(false)

    override fun requestPin(habitIds: List<Uuid>) = Unit

    override fun refresh() = Unit
}
