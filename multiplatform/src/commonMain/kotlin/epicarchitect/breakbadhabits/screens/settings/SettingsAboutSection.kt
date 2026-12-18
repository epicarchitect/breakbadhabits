package epicarchitect.breakbadhabits.screens.settings

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import epicarchitect.breakbadhabits.infrastructure.AppBuildConfig
import epicarchitect.breakbadhabits.infrastructure.AppPlatform
import epicarchitect.breakbadhabits.premium.isRuStoreInstalled
import epicarchitect.breakbadhabits.resources.Res
import epicarchitect.breakbadhabits.resources.settings_about_rate
import epicarchitect.breakbadhabits.resources.settings_about_title
import epicarchitect.breakbadhabits.resources.settings_about_version
import epicarchitect.breakbadhabits.resources.settings_source_code
import epicarchitect.breakbadhabits.resources.settings_support_contact
import epicarchitect.breakbadhabits.uikit.PreviewTheme
import epicarchitect.breakbadhabits.url.AppStoreAppUrl
import epicarchitect.breakbadhabits.url.GooglePlayAppUrl
import epicarchitect.breakbadhabits.url.RuStoreAppUrl
import epicarchitect.breakbadhabits.url.SourceCodeUrl
import epicarchitect.breakbadhabits.url.SupportEmail
import epicarchitect.breakbadhabits.url.openUrl
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun SettingsAboutSection(versionName: String) {
    SettingsSection(title = stringResource(Res.string.settings_about_title)) {
        SettingsLinkItem(
            imageVector = Icons.Filled.Star,
            text = stringResource(Res.string.settings_about_rate),
            onClick = { openUrl(appRatingUrl()) },
        )
        SettingsDivider()
        SettingsLinkItem(
            imageVector = Icons.Filled.Email,
            text = stringResource(Res.string.settings_support_contact),
            supportingText = SupportEmail,
            onClick = { openUrl("mailto:$SupportEmail") },
        )
        SettingsDivider()
        SettingsLinkItem(
            imageVector = Icons.Filled.Code,
            text = stringResource(Res.string.settings_source_code),
            onClick = { openUrl(SourceCodeUrl) },
        )
        SettingsDivider()
        ListItem(
            leadingContent = {
                Icon(
                    imageVector = Icons.Filled.Info,
                    contentDescription = null,
                )
            },
            content = {
                Text(text = stringResource(Res.string.settings_about_version))
            },
            trailingContent = {
                Text(
                    text = versionName,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
        )
    }
}

// RuStore is the priority store: prefer it when installed, even in the Google Play build.
private fun appRatingUrl(): String = when (AppBuildConfig.platform) {
    AppPlatform.Ios -> AppStoreAppUrl

    AppPlatform.Android -> if (isRuStoreInstalled()) {
        RuStoreAppUrl
    } else {
        GooglePlayAppUrl
    }
}

@Preview(locale = "en")
@Preview(locale = "ru")
@Composable
private fun SettingsAboutSectionPreview() {
    PreviewTheme {
        SettingsAboutSection(versionName = "1.0.0")
    }
}
