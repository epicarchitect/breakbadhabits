package epicarchitect.breakbadhabits.screens.settings

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.Card
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import epicarchitect.breakbadhabits.resources.Res
import epicarchitect.breakbadhabits.resources.settings_widget_add
import epicarchitect.breakbadhabits.resources.settings_widget_description
import epicarchitect.breakbadhabits.uikit.PreviewTheme
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun SettingsWidgetItem(onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, top = 8.dp, end = 16.dp),
    ) {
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
private fun SettingsWidgetItemPreview() {
    PreviewTheme {
        SettingsWidgetItem(onClick = {})
    }
}
