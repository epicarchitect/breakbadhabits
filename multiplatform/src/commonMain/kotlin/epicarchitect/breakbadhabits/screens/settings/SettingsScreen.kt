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
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import epicarchitect.breakbadhabits.app.AppRoute
import epicarchitect.breakbadhabits.app.LocalNavBackStack
import epicarchitect.breakbadhabits.app.push
import epicarchitect.breakbadhabits.appupdate.AppUpdateOfferCard
import epicarchitect.breakbadhabits.infrastructure.AnalyticsOperator
import epicarchitect.breakbadhabits.infrastructure.AppBuildConfig
import epicarchitect.breakbadhabits.infrastructure.AppDatabase
import epicarchitect.breakbadhabits.infrastructure.AppPlatform
import epicarchitect.breakbadhabits.infrastructure.AppUpdateHandler
import epicarchitect.breakbadhabits.infrastructure.AppWidgetManager
import epicarchitect.breakbadhabits.infrastructure.PremiumStore
import epicarchitect.breakbadhabits.premium.PremiumState
import epicarchitect.breakbadhabits.screens.habits.widgets.creation.HabitsWidgetAddErrorDialog
import epicarchitect.breakbadhabits.uikit.AdaptiveContent
import epicarchitect.breakbadhabits.uikit.rememberAsyncAction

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
    SettingsWidgetsEntry()
    SettingsDataSection()
    SettingsPrivacySection()
    SettingsAboutSection()
    if (AppBuildConfig.platform != AppPlatform.Ios) {
        SettingsOtherAppsSection()
    }
}

@Composable
private fun SettingsWidgetsEntry() {
    val navBackStack = LocalNavBackStack.current
    val habits by remember {
        AppDatabase.habitsDao.habitsWithLastEvent()
    }.collectAsState(null)
    val pinSupported by AppWidgetManager.isRequestPinAppWidgetSupported.collectAsState()
    val premiumState by PremiumStore.premiumState.collectAsState()
    val widgetsAvailable = AppBuildConfig.platform != AppPlatform.Ios &&
        (PremiumStore.purchasesAvailable || premiumState is PremiumState.Active)
    var showManualWidgetAddDialog by rememberSaveable { mutableStateOf(false) }
    var showPinError by rememberSaveable { mutableStateOf(false) }
    val pinAction = rememberAsyncAction(
        onError = { exception ->
            AnalyticsOperator.logError(exception)
            showPinError = true
        },
    ) {
        AppWidgetManager.requestPinHabitsWidget()
    }

    if (widgetsAvailable && habits?.isNotEmpty() == true) {
        SettingsWidgetsSection(
            onClick = {
                when {
                    premiumState == PremiumState.Loading -> Unit
                    premiumState is PremiumState.Active && pinSupported -> pinAction.invoke()
                    premiumState is PremiumState.Active -> showManualWidgetAddDialog = true
                    else -> navBackStack.push(AppRoute.HabitsWidgetPremium)
                }
            },
        )
    }

    if (showManualWidgetAddDialog) {
        HabitsWidgetManualAddDialog(
            onDismiss = { showManualWidgetAddDialog = false },
        )
    }

    if (showPinError) {
        HabitsWidgetAddErrorDialog(
            onDismiss = { showPinError = false },
        )
    }
}
