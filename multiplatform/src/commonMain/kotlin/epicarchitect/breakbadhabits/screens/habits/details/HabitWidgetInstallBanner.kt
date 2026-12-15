package epicarchitect.breakbadhabits.screens.habits.details

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import epicarchitect.breakbadhabits.database.HabitWidget
import epicarchitect.breakbadhabits.database.OfferInfo
import epicarchitect.breakbadhabits.infrastructure.AnalyticsOperator
import epicarchitect.breakbadhabits.infrastructure.AppDatabase
import epicarchitect.breakbadhabits.infrastructure.AppWidgetManager
import epicarchitect.breakbadhabits.infrastructure.PremiumStore
import epicarchitect.breakbadhabits.premium.PremiumState
import epicarchitect.breakbadhabits.resources.Res
import epicarchitect.breakbadhabits.resources.habit_widget_add
import epicarchitect.breakbadhabits.resources.habit_widget_banner_description
import epicarchitect.breakbadhabits.resources.habit_widget_banner_title
import epicarchitect.breakbadhabits.resources.habit_widget_premium_open
import epicarchitect.breakbadhabits.screens.habits.widgets.creation.HabitWidgetAddErrorDialog
import epicarchitect.breakbadhabits.screens.root.LocalNavBackStack
import epicarchitect.breakbadhabits.screens.root.RootRoute
import epicarchitect.breakbadhabits.screens.root.push
import epicarchitect.breakbadhabits.uikit.PreviewTheme
import epicarchitect.breakbadhabits.uikit.rememberAsyncAction
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Clock
import kotlin.uuid.Uuid

private const val HabitWidgetBannerKeyPrefix = "habit_widget_banner_"

internal fun habitWidgetBannerKey(habitId: Uuid): String = HabitWidgetBannerKeyPrefix + habitId

internal fun habitWidgetInstallBannerVisible(
    widgetAvailable: Boolean,
    premiumState: PremiumState,
    dismissed: Boolean?,
    widgets: List<HabitWidget>?,
    habitId: Uuid,
): Boolean? {
    if (premiumState == PremiumState.Loading || dismissed == null || widgets == null) return null
    return widgetAvailable &&
        dismissed.not() &&
        widgets.none { habitId in it.habitIds }
}

@Composable
internal fun rememberHabitWidgetInstallBannerVisible(habitId: Uuid): Boolean? {
    val widgetAvailable by AppWidgetManager.isAvailable.collectAsState()
    val premiumState by PremiumStore.premiumState.collectAsState()
    val widgets by remember {
        AppDatabase.habitWidgetDao.habitWidgets()
    }.collectAsState(null)
    val dismissed by remember(habitId) {
        AppDatabase.offerInfoDao.get(habitWidgetBannerKey(habitId))
            .map { it != null }
    }.collectAsState(null)
    return habitWidgetInstallBannerVisible(
        widgetAvailable = widgetAvailable,
        premiumState = premiumState,
        dismissed = dismissed,
        widgets = widgets,
        habitId = habitId,
    )
}

@Composable
internal fun HabitWidgetInstallSection(
    habitId: Uuid,
    modifier: Modifier = Modifier,
) {
    val premiumState by PremiumStore.premiumState.collectAsState()
    val navBackStack = LocalNavBackStack.current
    val onDismiss = rememberHabitWidgetBannerDismiss(habitId = habitId)
    var showPinError by remember { mutableStateOf(false) }
    val pinAction = rememberAsyncAction(
        onError = { exception ->
            AnalyticsOperator.logError(exception)
            showPinError = true
        },
    ) {
        AppWidgetManager.requestPin(listOf(habitId))
    }

    HabitWidgetInstallBanner(
        modifier = modifier,
        isPremium = premiumState is PremiumState.Active,
        isInstalling = pinAction.isRunning,
        onInstall = {
            if (premiumState is PremiumState.Active) {
                pinAction.invoke()
            } else {
                navBackStack.push(RootRoute.HabitWidgetPremium)
            }
        },
        onDismiss = onDismiss,
    )

    if (showPinError) {
        HabitWidgetAddErrorDialog(
            onDismiss = { showPinError = false },
        )
    }
}

@Composable
private fun rememberHabitWidgetBannerDismiss(habitId: Uuid): () -> Unit {
    val scope = rememberCoroutineScope()
    return remember(scope, habitId) {
        {
            scope.launch {
                withContext(NonCancellable) {
                    AppDatabase.offerInfoDao.save(
                        OfferInfo(
                            id = habitWidgetBannerKey(habitId),
                            dismissTime = Clock.System.now(),
                        ),
                    )
                }
            }
        }
    }
}

@Composable
internal fun HabitWidgetInstallBanner(
    isPremium: Boolean,
    onInstall: () -> Unit,
    onDismiss: () -> Unit,
    isInstalling: Boolean,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
    ) {
        Box(
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, top = 14.dp, end = 16.dp, bottom = 6.dp),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(end = 36.dp),
                ) {
                    Text(
                        text = stringResource(Res.string.habit_widget_banner_title),
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Spacer(Modifier.height(5.dp))
                    Text(
                        text = stringResource(Res.string.habit_widget_banner_description),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.height(2.dp))
                HabitWidgetInstallAction(
                    isPremium = isPremium,
                    onInstall = onInstall,
                    isInstalling = isInstalling,
                )
            }
            HabitWidgetInstallDismissButton(onDismiss = onDismiss)
        }
    }
}

@Composable
private fun HabitWidgetInstallAction(
    isPremium: Boolean,
    onInstall: () -> Unit,
    isInstalling: Boolean,
) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(
            space = 4.dp,
            alignment = Alignment.End,
        ),
    ) {
        TextButton(
            enabled = isInstalling.not(),
            onClick = onInstall,
            colors = ButtonDefaults.textButtonColors(
                contentColor = MaterialTheme.colorScheme.primary,
            ),
        ) {
            if (isInstalling) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 1.5.dp,
                )
            } else {
                Text(
                    text = stringResource(
                        if (isPremium) {
                            Res.string.habit_widget_add
                        } else {
                            Res.string.habit_widget_premium_open
                        },
                    ),
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}

@Composable
private fun BoxScope.HabitWidgetInstallDismissButton(onDismiss: () -> Unit) {
    IconButton(
        modifier = Modifier.align(Alignment.TopEnd),
        onClick = onDismiss,
    ) {
        Icon(
            modifier = Modifier.size(18.dp),
            imageVector = Icons.Filled.Close,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Preview(locale = "en")
@Preview(locale = "ru")
@Composable
private fun HabitWidgetInstallBannerPreview() {
    PreviewTheme {
        HabitWidgetInstallBanner(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            isPremium = true,
            isInstalling = false,
            onInstall = {},
            onDismiss = {},
        )
    }
}

@Preview(locale = "en")
@Preview(locale = "ru")
@Composable
private fun HabitWidgetInstallBannerInstallingPreview() {
    PreviewTheme {
        HabitWidgetInstallBanner(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            isPremium = true,
            isInstalling = true,
            onInstall = {},
            onDismiss = {},
        )
    }
}

@Preview(locale = "en", fontScale = 2f)
@Preview(locale = "ru", fontScale = 2f)
@Composable
private fun HabitWidgetInstallBannerLargeFontPreview() {
    PreviewTheme {
        HabitWidgetInstallBanner(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            isPremium = true,
            isInstalling = false,
            onInstall = {},
            onDismiss = {},
        )
    }
}

@Preview(locale = "en")
@Preview(locale = "ru")
@Composable
private fun HabitWidgetInstallBannerNonPremiumPreview() {
    PreviewTheme {
        HabitWidgetInstallBanner(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            isPremium = false,
            isInstalling = false,
            onInstall = {},
            onDismiss = {},
        )
    }
}

@Preview(locale = "en", fontScale = 2f)
@Preview(locale = "ru", fontScale = 2f)
@Composable
private fun HabitWidgetInstallBannerEmptyDetailsPreview() {
    PreviewTheme {
        Column(modifier = Modifier.fillMaxSize()) {
            HabitDetailsEmptyState(
                modifier = Modifier.weight(1f),
                onRecordSlip = {},
            )
            HabitWidgetInstallBanner(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                isPremium = true,
                isInstalling = false,
                onInstall = {},
                onDismiss = {},
            )
        }
    }
}
