package epicarchitect.breakbadhabits.screens.settings

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.tooling.preview.Preview
import epicarchitect.breakbadhabits.infrastructure.PremiumStore
import epicarchitect.breakbadhabits.premium.PremiumState
import epicarchitect.breakbadhabits.resources.Res
import epicarchitect.breakbadhabits.resources.settings_widget_add
import epicarchitect.breakbadhabits.resources.settings_widget_description
import epicarchitect.breakbadhabits.resources.settings_widget_premium_description
import epicarchitect.breakbadhabits.resources.settings_widgets_title
import epicarchitect.breakbadhabits.uikit.PreviewTheme
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun SettingsWidgetsSection(onClick: () -> Unit) {
    val premiumState by PremiumStore.premiumState.collectAsState()
    SettingsWidgetsSectionContent(
        isPremium = premiumState is PremiumState.Active,
        onClick = onClick,
    )
}

@Composable
private fun SettingsWidgetsSectionContent(
    isPremium: Boolean,
    onClick: () -> Unit,
) {
    SettingsSection(title = stringResource(Res.string.settings_widgets_title)) {
        SettingsLinkItem(
            imageVector = Icons.Filled.Widgets,
            text = stringResource(Res.string.settings_widget_add),
            supportingText = stringResource(
                if (isPremium) {
                    Res.string.settings_widget_description
                } else {
                    Res.string.settings_widget_premium_description
                },
            ),
            onClick = onClick,
        )
    }
}

@Preview(locale = "en")
@Preview(locale = "ru")
@Composable
private fun SettingsWidgetsSectionPremiumPreview() {
    PreviewTheme {
        SettingsWidgetsSectionContent(
            isPremium = true,
            onClick = {},
        )
    }
}

@Preview(locale = "en")
@Preview(locale = "ru")
@Composable
private fun SettingsWidgetsSectionNonPremiumPreview() {
    PreviewTheme {
        SettingsWidgetsSectionContent(
            isPremium = false,
            onClick = {},
        )
    }
}
