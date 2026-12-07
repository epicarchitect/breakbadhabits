package epicarchitect.breakbadhabits.analytics

import kotlinx.coroutines.flow.StateFlow

interface AnalyticsOperator {
    val isEnabled: StateFlow<Boolean>

    fun setEnabled(enabled: Boolean)

    fun logEvent(
        name: String,
        parameters: Map<String, Any> = emptyMap(),
    )

    fun setUserProperty(
        name: String,
        value: String?,
    )

    fun logError(throwable: Throwable)
}
