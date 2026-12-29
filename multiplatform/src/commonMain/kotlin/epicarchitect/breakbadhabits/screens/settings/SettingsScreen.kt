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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import epicarchitect.breakbadhabits.app.AppRoute
import epicarchitect.breakbadhabits.app.LocalNavBackStack
import epicarchitect.breakbadhabits.app.push
import epicarchitect.breakbadhabits.appupdate.AppUpdateOfferCard
import epicarchitect.breakbadhabits.infrastructure.AppBuildConfig
import epicarchitect.breakbadhabits.infrastructure.AppPlatform
import epicarchitect.breakbadhabits.infrastructure.AppUpdateHandler
import epicarchitect.breakbadhabits.infrastructure.AppWidgetManager
import epicarchitect.breakbadhabits.infrastructure.PremiumStore
import epicarchitect.breakbadhabits.premium.PremiumState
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
    val navBackStack = LocalNavBackStack.current
    val appUpdateCanBeShown by AppUpdateHandler.updateAvailable.collectAsState()
    val pinSupported by AppWidgetManager.isRequestPinAppWidgetSupported.collectAsState()
    val premiumState by PremiumStore.premiumState.collectAsState()
    var showManualWidgetAddDialog by rememberSaveable { mutableStateOf(false) }

    if (AppBuildConfig.platform != AppPlatform.Ios) {
        SettingsPremiumItem()
    }
    if (appUpdateCanBeShown) {
        AppUpdateOfferCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, top = 8.dp, end = 16.dp),
        )
    }
    if (AppBuildConfig.platform != AppPlatform.Ios &&
        (PremiumStore.purchasesAvailable || premiumState is PremiumState.Active)
    ) {
        SettingsWidgetsSection(
            onClick = {
                when {
                    premiumState == PremiumState.Loading -> Unit
                    pinSupported -> navBackStack.push(AppRoute.HabitsWidgetPin)
                    premiumState is PremiumState.Active -> showManualWidgetAddDialog = true
                    else -> navBackStack.push(AppRoute.HabitsWidgetPremium)
                }
            },
        )
    }
    SettingsDataSection()
    SettingsPrivacySection()
    SettingsAboutSection()
    if (AppBuildConfig.platform != AppPlatform.Ios) {
        SettingsOtherAppsSection()
    }

    if (showManualWidgetAddDialog) {
        HabitsWidgetManualAddDialog(
            onDismiss = { showManualWidgetAddDialog = false },
        )
    }
}
