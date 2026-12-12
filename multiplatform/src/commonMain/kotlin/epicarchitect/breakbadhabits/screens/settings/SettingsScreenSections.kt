package epicarchitect.breakbadhabits.screens.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Description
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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import epicarchitect.breakbadhabits.appupdate.AppUpdateOfferCard
import epicarchitect.breakbadhabits.infrastructure.AppBuildConfig
import epicarchitect.breakbadhabits.infrastructure.AppDatabase
import epicarchitect.breakbadhabits.infrastructure.AppPlatform
import epicarchitect.breakbadhabits.infrastructure.analyticsOperator
import epicarchitect.breakbadhabits.infrastructure.premiumStore
import epicarchitect.breakbadhabits.premium.PremiumState
import epicarchitect.breakbadhabits.resources.Res
import epicarchitect.breakbadhabits.resources.paywall_title
import epicarchitect.breakbadhabits.resources.settings_analytics_description
import epicarchitect.breakbadhabits.resources.settings_analytics_short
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
import epicarchitect.breakbadhabits.uikit.AppBackButton
import epicarchitect.breakbadhabits.uikit.AppTopBar
import epicarchitect.breakbadhabits.uikit.PreviewTheme
import epicarchitect.breakbadhabits.url.PrivacyPolicyUrl
import epicarchitect.breakbadhabits.url.SourceCodeUrl
import epicarchitect.breakbadhabits.url.TermsOfUseUrl
import epicarchitect.breakbadhabits.url.openUrl
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun SettingsTopBar() {
    val navBackStack = LocalNavBackStack.current
    AppTopBar(
        title = stringResource(Res.string.settings_title),
        navigationIcon = {
            AppBackButton(onClick = { navBackStack.removeLastOrNull() })
        },
    )
}

@Preview(locale = "en")
@Preview(locale = "ru")
@Composable
private fun SettingsTopBarPreview() {
    PreviewTheme {
        val navBackStack = remember { NavBackStack<NavKey>(RootRoute.Settings) }
        CompositionLocalProvider(LocalNavBackStack provides navBackStack) {
            SettingsTopBar()
        }
    }
}

@Composable
internal fun SettingsPremiumItem() {
    val navBackStack = LocalNavBackStack.current
    val premiumState by premiumStore.premiumState.collectAsState()
    val isPremium = premiumState is PremiumState.Active
    val premiumLoaded = premiumState != PremiumState.Loading
    val premiumStatus by remember {
        AppDatabase.premiumStatusDao.get()
    }.collectAsState(initial = null)
    var manageDialogVisible by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, top = 8.dp, end = 16.dp),
    ) {
        ListItem(
            modifier = Modifier.clickable(enabled = premiumLoaded) {
                if (isPremium) {
                    manageDialogVisible = true
                } else {
                    navBackStack.push(RootRoute.Paywall)
                }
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
            trailingContent = if (premiumLoaded) {
                { SettingsPremiumTrailingIcon() }
            } else {
                null
            },
        )
    }

    val currentPremiumStatus = premiumStatus
    if (manageDialogVisible && currentPremiumStatus != null) {
        PremiumStatusDialog(
            premiumStatus = currentPremiumStatus,
            onDismiss = { manageDialogVisible = false },
        )
    }
}

@Composable
private fun SettingsPremiumSupportingContent(premiumState: PremiumState) {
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
private fun SettingsPremiumTrailingIcon() {
    Icon(
        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
internal fun SettingsUpdateItem() {
    AppUpdateOfferCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, top = 8.dp, end = 16.dp),
    )
}

@Composable
internal fun SettingsPrivacySection() {
    val analyticsEnabled by analyticsOperator.isEnabled.collectAsState()

    Column(modifier = Modifier.padding(horizontal = 16.dp)) {
        SettingsSectionTitle(stringResource(Res.string.settings_privacy_title))
        Card(modifier = Modifier.fillMaxWidth()) {
            SettingsLinkItem(
                imageVector = Icons.Filled.PrivacyTip,
                text = stringResource(Res.string.settings_privacy_policy),
                onClick = { openUrl(PrivacyPolicyUrl) },
            )
            SettingsDivider()
            SettingsLinkItem(
                imageVector = Icons.Filled.Description,
                text = stringResource(Res.string.settings_terms_of_use),
                onClick = { openUrl(TermsOfUseUrl) },
            )
            SettingsDivider()
            SettingsLinkItem(
                imageVector = Icons.Filled.Code,
                text = stringResource(Res.string.settings_source_code),
                onClick = { openUrl(SourceCodeUrl) },
            )
            if (AppBuildConfig.platform != AppPlatform.Ios) {
                SettingsDivider()
                SettingsAnalyticsItem(
                    analyticsEnabled = analyticsEnabled,
                    onAnalyticsChange = analyticsOperator::setEnabled,
                )
            }
        }
    }
}

@Preview(locale = "en")
@Preview(locale = "ru")
@Composable
private fun SettingsPrivacySectionPreview() {
    PreviewTheme {
        SettingsPrivacySection()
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
internal fun SettingsLinkItem(
    imageVector: ImageVector,
    text: String,
    onClick: () -> Unit,
    supportingText: String? = null,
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
        supportingContent = supportingText?.let { value ->
            { Text(text = value) }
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
