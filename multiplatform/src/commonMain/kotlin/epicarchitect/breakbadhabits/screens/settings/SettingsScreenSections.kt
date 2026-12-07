package epicarchitect.breakbadhabits.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import epicarchitect.breakbadhabits.appupdate.AppUpdateOfferCard
import epicarchitect.breakbadhabits.infrastructure.AppBuildConfig
import epicarchitect.breakbadhabits.infrastructure.AppPlatform
import epicarchitect.breakbadhabits.infrastructure.analyticsOperator
import epicarchitect.breakbadhabits.infrastructure.appUpdateHandler
import epicarchitect.breakbadhabits.infrastructure.premiumStore
import epicarchitect.breakbadhabits.premium.PremiumState
import epicarchitect.breakbadhabits.resources.Res
import epicarchitect.breakbadhabits.resources.paywall_title
import epicarchitect.breakbadhabits.resources.settings_analytics_description
import epicarchitect.breakbadhabits.resources.settings_analytics_short
import epicarchitect.breakbadhabits.resources.settings_backup_create
import epicarchitect.breakbadhabits.resources.settings_backup_restore
import epicarchitect.breakbadhabits.resources.settings_data_title
import epicarchitect.breakbadhabits.resources.settings_delete_all_data
import epicarchitect.breakbadhabits.resources.settings_premium_active_description
import epicarchitect.breakbadhabits.resources.settings_premium_unlock_description
import epicarchitect.breakbadhabits.resources.settings_privacy_policy
import epicarchitect.breakbadhabits.resources.settings_privacy_title
import epicarchitect.breakbadhabits.resources.settings_source_code
import epicarchitect.breakbadhabits.resources.settings_terms_of_use
import epicarchitect.breakbadhabits.resources.settings_title
import epicarchitect.breakbadhabits.screens.root.LocalNavBackStack
import epicarchitect.breakbadhabits.screens.root.RootRoute
import epicarchitect.breakbadhabits.screens.root.push
import epicarchitect.breakbadhabits.uikit.AdaptiveContent
import epicarchitect.breakbadhabits.uikit.AppBackButton
import epicarchitect.breakbadhabits.uikit.AppTopBar
import epicarchitect.breakbadhabits.url.PRIVACY_POLICY_URL
import epicarchitect.breakbadhabits.url.SOURCE_CODE_URL
import epicarchitect.breakbadhabits.url.TERMS_OF_USE_URL
import epicarchitect.breakbadhabits.url.openUrl
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun SettingsContent(
    state: SettingsScreenState,
    actions: SettingsScreenActions,
    modifier: Modifier = Modifier,
) {
    val navBackStack = LocalNavBackStack.current
    val appUpdateCanBeShown by appUpdateHandler.updateAvailable.collectAsState()
    val analyticsEnabled by analyticsOperator.isEnabled.collectAsState()
    val premiumState by premiumStore.premiumState.collectAsState()
    val navigationBarBottom = WindowInsets.navigationBars
        .asPaddingValues()
        .calculateBottomPadding()

    LazyColumn(
        modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 24.dp + navigationBarBottom),
        state = rememberLazyListState(),
    ) {
        item(key = "top_bar") {
            AppTopBar(
                title = stringResource(Res.string.settings_title),
                navigationIcon = {
                    AppBackButton(onClick = { navBackStack.removeLastOrNull() })
                },
            )
        }

        if (AppBuildConfig.platform != AppPlatform.Ios) {
            item(key = "premium") {
                SettingsPremiumItem(
                    premiumState = premiumState,
                    onOpenPaywall = { navBackStack.push(RootRoute.Paywall) },
                )
            }
        }

        if (appUpdateCanBeShown) {
            item(key = "update") {
                SettingsUpdateItem()
            }
        }

        item(key = "data_section") {
            SettingsDataSection(
                onCreateBackup = actions.exportAction::invoke,
                onRestoreBackup = actions.backupImportLauncher::launch,
                onDeleteAllData = state::requestDeleteAllData,
            )
        }

        item(key = "privacy_section") {
            SettingsPrivacySection(
                analyticsEnabled = analyticsEnabled,
                onAnalyticsChange = analyticsOperator::setEnabled,
            )
        }
    }
}

@Composable
internal fun SettingsPremiumItem(
    premiumState: PremiumState,
    onOpenPaywall: () -> Unit,
) {
    val isPremium = premiumState is PremiumState.Active
    val premiumLoaded = premiumState != PremiumState.Loading
    AdaptiveContent {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, top = 8.dp, end = 16.dp),
        ) {
            ListItem(
                modifier = Modifier.clickable(enabled = premiumLoaded && !isPremium) {
                    onOpenPaywall()
                },
                leadingContent = {
                    Icon(
                        imageVector = Icons.Filled.WorkspacePremium,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                },
                content = {
                    Text(text = stringResource(Res.string.paywall_title))
                },
                supportingContent = if (premiumLoaded) {
                    { SettingsPremiumSupportingContent(premiumState = premiumState) }
                } else {
                    null
                },
                trailingContent = if (isPremium || !premiumLoaded) {
                    null
                } else {
                    { SettingsPremiumTrailingIcon(premiumState = premiumState) }
                },
            )
        }
    }
}

@Composable
private fun SettingsPremiumSupportingContent(premiumState: PremiumState) {
    if (premiumState == PremiumState.Loading) return

    Text(
        text = stringResource(
            if (premiumState is PremiumState.Active) {
                Res.string.settings_premium_active_description
            } else {
                Res.string.settings_premium_unlock_description
            },
        ),
    )
}

@Composable
private fun SettingsPremiumTrailingIcon(premiumState: PremiumState) {
    if (premiumState is PremiumState.Active || premiumState == PremiumState.Loading) return

    Icon(
        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
internal fun SettingsUpdateItem() {
    AdaptiveContent {
        AppUpdateOfferCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, top = 8.dp, end = 16.dp),
        )
    }
}

@Composable
internal fun SettingsDataSection(
    onCreateBackup: () -> Unit,
    onRestoreBackup: () -> Unit,
    onDeleteAllData: () -> Unit,
) {
    AdaptiveContent {
        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            SettingsSectionTitle(stringResource(Res.string.settings_data_title))
            Card(modifier = Modifier.fillMaxWidth()) {
                ListItem(
                    modifier = Modifier.clickable { onCreateBackup() },
                    leadingContent = {
                        Icon(
                            imageVector = Icons.Filled.FileUpload,
                            contentDescription = null,
                        )
                    },
                    content = {
                        Text(text = stringResource(Res.string.settings_backup_create))
                    },
                )
                SettingsDivider()
                ListItem(
                    modifier = Modifier.clickable { onRestoreBackup() },
                    leadingContent = {
                        Icon(
                            imageVector = Icons.Filled.FileDownload,
                            contentDescription = null,
                        )
                    },
                    content = {
                        Text(text = stringResource(Res.string.settings_backup_restore))
                    },
                )
                SettingsDivider()
                ListItem(
                    modifier = Modifier.clickable { onDeleteAllData() },
                    leadingContent = {
                        Icon(
                            imageVector = Icons.Filled.DeleteForever,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                        )
                    },
                    content = {
                        Text(
                            text = stringResource(Res.string.settings_delete_all_data),
                            color = MaterialTheme.colorScheme.error,
                        )
                    },
                )
            }
        }
    }
}

@Composable
internal fun SettingsPrivacySection(
    analyticsEnabled: Boolean,
    onAnalyticsChange: (Boolean) -> Unit,
) {
    AdaptiveContent {
        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            SettingsSectionTitle(stringResource(Res.string.settings_privacy_title))
            Card(modifier = Modifier.fillMaxWidth()) {
                SettingsLinkItem(
                    imageVector = Icons.Filled.PrivacyTip,
                    text = stringResource(Res.string.settings_privacy_policy),
                    onClick = { openUrl(PRIVACY_POLICY_URL) },
                )
                SettingsDivider()
                SettingsLinkItem(
                    imageVector = Icons.Filled.Description,
                    text = stringResource(Res.string.settings_terms_of_use),
                    onClick = { openUrl(TERMS_OF_USE_URL) },
                )
                SettingsDivider()
                SettingsLinkItem(
                    imageVector = Icons.Filled.Code,
                    text = stringResource(Res.string.settings_source_code),
                    onClick = { openUrl(SOURCE_CODE_URL) },
                )
                if (AppBuildConfig.platform != AppPlatform.Ios) {
                    SettingsDivider()
                    SettingsAnalyticsItem(
                        analyticsEnabled = analyticsEnabled,
                        onAnalyticsChange = onAnalyticsChange,
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsAnalyticsItem(
    analyticsEnabled: Boolean,
    onAnalyticsChange: (Boolean) -> Unit,
) {
    ListItem(
        modifier = Modifier.toggleable(
            value = analyticsEnabled,
            role = Role.Switch,
            onValueChange = onAnalyticsChange,
        ),
        leadingContent = {
            Icon(
                imageVector = Icons.Filled.Insights,
                contentDescription = null,
            )
        },
        content = {
            Text(text = stringResource(Res.string.settings_analytics_short))
        },
        supportingContent = {
            Text(text = stringResource(Res.string.settings_analytics_description))
        },
        trailingContent = {
            Switch(
                checked = analyticsEnabled,
                onCheckedChange = null,
            )
        },
    )
}

@Composable
private fun SettingsLinkItem(
    imageVector: ImageVector,
    text: String,
    onClick: () -> Unit,
) {
    ListItem(
        modifier = Modifier.clickable { onClick() },
        leadingContent = {
            Icon(
                imageVector = imageVector,
                contentDescription = null,
            )
        },
        content = {
            Text(text = text)
        },
        trailingContent = {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
    )
}

@Composable
internal fun SettingsSectionTitle(text: String) {
    Text(
        modifier = Modifier.padding(start = 4.dp, top = 24.dp, bottom = 8.dp),
        text = text.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
internal fun SettingsDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(start = 56.dp),
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
    )
}
