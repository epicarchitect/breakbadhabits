package epicarchitect.breakbadhabits.analytics

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object IosAnalytics : AnalyticsOperator {
    private val isEnabledState = MutableStateFlow(false)
    override val isEnabled: StateFlow<Boolean> = isEnabledState.asStateFlow()

    override fun setEnabled(enabled: Boolean) {
        isEnabledState.value = enabled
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
