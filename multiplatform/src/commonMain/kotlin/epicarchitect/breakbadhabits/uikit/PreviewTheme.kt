package epicarchitect.breakbadhabits.uikit

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import epicarchitect.breakbadhabits.config.AppBuildConfig
import epicarchitect.breakbadhabits.infrastructure.AppBuildConfig
import epicarchitect.breakbadhabits.infrastructure.AppPlatform
import epicarchitect.breakbadhabits.infrastructure.TargetStore
import epicarchitect.breakbadhabits.screens.root.LocalNavBackStack

@Composable
expect fun PreviewTheme(content: @Composable () -> Unit)

@Composable
internal fun PreviewThemeContent(content: @Composable () -> Unit) {
    remember {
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
