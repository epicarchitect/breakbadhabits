package epicarchitect.breakbadhabits.analytics

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

object IosAnalytics : AnalyticsOperator {
    override val isEnabled: StateFlow<Boolean>
        field = MutableStateFlow(false)

    override fun setEnabled(enabled: Boolean) {
        isEnabled.value = enabled
    }

    override fun logEvent(
        name: String,
        parameters: Map<String, Any>,
    ) = Unit

    override fun setUserProperty(
        name: String,
        value: String?,
    ) = Unit

    override fun logError(throwable: Throwable) = Unit
}
