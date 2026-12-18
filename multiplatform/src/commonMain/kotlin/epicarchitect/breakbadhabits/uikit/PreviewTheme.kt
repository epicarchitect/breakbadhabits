package epicarchitect.breakbadhabits.uikit

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import epicarchitect.breakbadhabits.analytics.AnalyticsOperator
import epicarchitect.breakbadhabits.config.AppBuildConfig
import epicarchitect.breakbadhabits.infrastructure.AnalyticsOperator
import epicarchitect.breakbadhabits.infrastructure.AppBuildConfig
import epicarchitect.breakbadhabits.infrastructure.AppPlatform
import epicarchitect.breakbadhabits.infrastructure.TargetStore
import epicarchitect.breakbadhabits.screens.root.LocalNavBackStack
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

@Composable
fun PreviewTheme(content: @Composable () -> Unit) {
    remember {
        AnalyticsOperator = PreviewAnalyticsOperator
        AppBuildConfig = PreviewAppBuildConfig
    }
    val navBackStack = remember { NavBackStack<NavKey>() }

    CompositionLocalProvider(LocalNavBackStack provides navBackStack) {
        AppTheme(content)
    }
}

private object PreviewAppBuildConfig : AppBuildConfig {
    override val platform = AppPlatform.Android
    override val isDebug = true
    override val versionName = "1.0.0"
    override val versionCode = 1
    override val targetStore = TargetStore.RuStore
}

private object PreviewAnalyticsOperator : AnalyticsOperator {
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
