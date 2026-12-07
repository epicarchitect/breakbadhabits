@file:Suppress("MagicNumber")

package epicarchitect.breakbadhabits.screens.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import epicarchitect.breakbadhabits.uikit.PreviewTheme

@Preview(widthDp = 360, heightDp = 440, name = "Settings rows")
@Composable
private fun SettingsRowsPreview() {
    PreviewTheme {
        SettingsPreviewContent()
    }
}

@Composable
private fun SettingsPreviewContent() {
    Column(Modifier.padding(16.dp)) {
        SettingsSectionTitle("Данные")
        Card(modifier = Modifier.fillMaxWidth()) {
            ListItem(
                modifier = Modifier.clickable {},
                leadingContent = {
                    Icon(imageVector = Icons.Filled.FileUpload, contentDescription = null)
                },
                content = { Text("Создать резервную копию") },
            )
            SettingsDivider()
            ListItem(
                modifier = Modifier.clickable {},
                leadingContent = {
                    Icon(imageVector = Icons.Filled.FileDownload, contentDescription = null)
                },
                content = { Text("Восстановить из резервной копии") },
            )
            SettingsDivider()
            ListItem(
                modifier = Modifier.toggleable(
                    value = true,
                    role = Role.Switch,
                    onValueChange = {},
                ),
                leadingContent = {
                    Icon(imageVector = Icons.Filled.Insights, contentDescription = null)
                },
                content = { Text("Аналитика") },
                supportingContent = { Text("Помогает улучшать приложение") },
                trailingContent = {
                    Switch(checked = true, onCheckedChange = null)
                },
            )
            SettingsDivider()
            ListItem(
                modifier = Modifier.clickable {},
                leadingContent = {
                    Icon(
                        imageVector = Icons.Filled.DeleteForever,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                    )
                },
                content = {
                    Text(
                        text = "Удалить все данные",
                        color = MaterialTheme.colorScheme.error,
                    )
                },
            )
        }
    }
}
