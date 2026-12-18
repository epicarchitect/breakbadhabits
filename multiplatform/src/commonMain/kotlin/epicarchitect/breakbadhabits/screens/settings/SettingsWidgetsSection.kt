package epicarchitect.breakbadhabits.screens.settings

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import epicarchitect.breakbadhabits.resources.Res
import epicarchitect.breakbadhabits.resources.settings_widget_add
import epicarchitect.breakbadhabits.resources.settings_widget_description
import epicarchitect.breakbadhabits.resources.settings_widgets_title
import epicarchitect.breakbadhabits.uikit.PreviewTheme
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun SettingsWidgetsSection(onClick: () -> Unit) {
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
        SettingsWidgetsSection(onClick = {})
    }
}
