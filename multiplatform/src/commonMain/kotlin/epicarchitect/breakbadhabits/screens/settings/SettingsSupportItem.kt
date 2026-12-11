package epicarchitect.breakbadhabits.screens.settings

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material3.Card
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import epicarchitect.breakbadhabits.resources.Res
import epicarchitect.breakbadhabits.resources.settings_support_contact
import epicarchitect.breakbadhabits.uikit.PreviewTheme
import epicarchitect.breakbadhabits.url.SupportEmail
import epicarchitect.breakbadhabits.url.openUrl
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun SettingsSupportItem() {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, top = 8.dp, end = 16.dp),
    ) {
        SettingsLinkItem(
            imageVector = Icons.Filled.Email,
            text = stringResource(Res.string.settings_support_contact),
            supportingText = SupportEmail,
            onClick = { openUrl("mailto:$SupportEmail") },
        )
    }
}

@Preview(locale = "en")
@Preview(locale = "ru")
@Composable
private fun SettingsSupportItemPreview() {
    PreviewTheme {
        SettingsSupportItem()
    }
}
