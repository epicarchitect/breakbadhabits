package epicarchitect.breakbadhabits.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import epicarchitect.breakbadhabits.infrastructure.AppBuildConfig
import epicarchitect.breakbadhabits.infrastructure.AppPlatform
import epicarchitect.breakbadhabits.infrastructure.AppUpdateHandler
import epicarchitect.breakbadhabits.infrastructure.AppWidgetManager
import epicarchitect.breakbadhabits.screens.root.LocalNavBackStack
import epicarchitect.breakbadhabits.screens.root.RootRoute
import epicarchitect.breakbadhabits.screens.root.push
import epicarchitect.breakbadhabits.uikit.AdaptiveContent

@Composable
fun SettingsScreen(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState()),
    ) {
        SettingsTopBar()
        AdaptiveContent {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(bottom = 24.dp),
            ) {
                SettingsScreenContent()
            }
        }
    }
}

@Composable
private fun SettingsScreenContent() {
    val navBackStack = LocalNavBackStack.current
    val appUpdateCanBeShown by AppUpdateHandler.updateAvailable.collectAsState()
    val widgetAvailable by AppWidgetManager.isAvailable.collectAsState()

    if (AppBuildConfig.platform != AppPlatform.Ios) {
        SettingsPremiumItem()
    }
    if (appUpdateCanBeShown) {
        SettingsUpdateItem()
    }
    if (widgetAvailable) {
        SettingsWidgetsSection(
            onClick = { navBackStack.push(RootRoute.HabitWidgetPin) },
        )
    }
    SettingsDataSection()
    SettingsPrivacySection()
    SettingsAboutSection()
    if (AppBuildConfig.platform != AppPlatform.Ios) {
        SettingsOtherAppsSection()
    }
}
