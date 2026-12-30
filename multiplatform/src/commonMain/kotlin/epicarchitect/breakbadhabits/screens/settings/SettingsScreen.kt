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
import epicarchitect.breakbadhabits.appupdate.AppUpdateOfferCard
import epicarchitect.breakbadhabits.infrastructure.AppUpdateHandler
import epicarchitect.breakbadhabits.uikit.AdaptiveContent

@Composable
fun SettingsScreen(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        SettingsTopBar()
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
        ) {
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
}

@Composable
private fun SettingsScreenContent() {
    val appUpdateCanBeShown by AppUpdateHandler.updateAvailable.collectAsState()
    val canShowWidgets = rememberSettingsWidgetsSectionCanBeShown()

    SettingsPremiumItem()
    if (appUpdateCanBeShown) {
        AppUpdateOfferCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, top = 8.dp, end = 16.dp),
        )
    }
    if (canShowWidgets) {
        SettingsWidgetsSection()
    }
    SettingsDataSection()
    SettingsPrivacySection()
    SettingsAboutSection()
    SettingsOtherAppsSection()
}
