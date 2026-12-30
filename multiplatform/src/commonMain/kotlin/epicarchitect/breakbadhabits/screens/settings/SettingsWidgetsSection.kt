package epicarchitect.breakbadhabits.screens.settings

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.tooling.preview.Preview
import epicarchitect.breakbadhabits.app.AppRoute
import epicarchitect.breakbadhabits.app.LocalNavBackStack
import epicarchitect.breakbadhabits.app.push
import epicarchitect.breakbadhabits.infrastructure.AnalyticsOperator
import epicarchitect.breakbadhabits.infrastructure.AppBuildConfig
import epicarchitect.breakbadhabits.infrastructure.AppDatabase
import epicarchitect.breakbadhabits.infrastructure.AppPlatform
import epicarchitect.breakbadhabits.infrastructure.AppWidgetManager
import epicarchitect.breakbadhabits.infrastructure.PremiumStore
import epicarchitect.breakbadhabits.premium.PremiumState
import epicarchitect.breakbadhabits.resources.Res
import epicarchitect.breakbadhabits.resources.settings_widget_add
import epicarchitect.breakbadhabits.resources.settings_widget_description
import epicarchitect.breakbadhabits.resources.settings_widgets_title
import epicarchitect.breakbadhabits.screens.habits.widgets.creation.HabitsWidgetAddErrorDialog
import epicarchitect.breakbadhabits.uikit.PreviewTheme
import epicarchitect.breakbadhabits.uikit.rememberAsyncAction
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun rememberSettingsWidgetsSectionCanBeShown(): Boolean {
    val habits by remember {
        AppDatabase.habitsDao.habitsWithLastEvent()
    }.collectAsState(null)
    val premiumState by PremiumStore.premiumState.collectAsState()
    val widgetsAvailable = AppBuildConfig.platform != AppPlatform.Ios &&
        (PremiumStore.purchasesAvailable || premiumState is PremiumState.Active)
    val hasHabits = habits?.isNotEmpty() == true

    return widgetsAvailable && hasHabits
}

@Composable
internal fun SettingsWidgetsSection() {
    val navBackStack = LocalNavBackStack.current
    val pinSupported by AppWidgetManager.isRequestPinAppWidgetSupported.collectAsState()
    val premiumState by PremiumStore.premiumState.collectAsState()
    var showManualWidgetAddDialog by rememberSaveable { mutableStateOf(false) }
    var showPinError by rememberSaveable { mutableStateOf(false) }
    val pinAction = rememberAsyncAction(
        onError = { exception ->
            AnalyticsOperator.logError(exception)
            showPinError = true
        },
        action = AppWidgetManager::requestPinHabitsWidget,
    )

    SettingsWidgetsSectionContent(
        onClick = {
            when {
                premiumState == PremiumState.Loading -> Unit
                premiumState is PremiumState.Active && pinSupported -> pinAction.invoke()
                premiumState is PremiumState.Active -> showManualWidgetAddDialog = true
                else -> navBackStack.push(AppRoute.HabitsWidgetPremium)
            }
        },
    )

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

@Composable
private fun SettingsWidgetsSectionContent(onClick: () -> Unit) {
    SettingsSection(title = stringResource(Res.string.settings_widgets_title)) {
        SettingsLinkItem(
            imageVector = Icons.Filled.Widgets,
            text = stringResource(Res.string.settings_widget_add),
            supportingText = stringResource(Res.string.settings_widget_description),
            onClick = onClick,
        )
    }
}

@Preview(locale = "en")
@Preview(locale = "ru")
@Composable
private fun SettingsWidgetsSectionPreview() {
    PreviewTheme {
        SettingsWidgetsSectionContent(onClick = {})
    }
}
