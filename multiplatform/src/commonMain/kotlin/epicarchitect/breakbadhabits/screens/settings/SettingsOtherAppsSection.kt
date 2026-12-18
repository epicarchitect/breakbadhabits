package epicarchitect.breakbadhabits.screens.settings

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import epicarchitect.breakbadhabits.premium.isRuStoreInstalled
import epicarchitect.breakbadhabits.resources.Res
import epicarchitect.breakbadhabits.resources.epictodolist_app_icon
import epicarchitect.breakbadhabits.resources.settings_other_apps_epictodolist_description
import epicarchitect.breakbadhabits.resources.settings_other_apps_epictodolist_title
import epicarchitect.breakbadhabits.resources.settings_other_apps_title
import epicarchitect.breakbadhabits.uikit.PreviewTheme
import epicarchitect.breakbadhabits.url.EpicTodoListGooglePlayUrl
import epicarchitect.breakbadhabits.url.EpicTodoListRuStoreUrl
import epicarchitect.breakbadhabits.url.openUrl
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun SettingsOtherAppsSection() {
    SettingsSection(title = stringResource(Res.string.settings_other_apps_title)) {
        ListItem(
            modifier = Modifier.clickable {
                // RuStore is the priority store: prefer it when installed, even in the Google Play build.
                openUrl(
                    if (isRuStoreInstalled()) {
                        EpicTodoListRuStoreUrl
                    } else {
                        EpicTodoListGooglePlayUrl
                    },
                )
            },
            leadingContent = {
                Image(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(MaterialTheme.shapes.small),
                    painter = painterResource(Res.drawable.epictodolist_app_icon),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                )
            },
            content = {
                Text(text = stringResource(Res.string.settings_other_apps_epictodolist_title))
            },
            supportingContent = {
                Text(
                    text = stringResource(Res.string.settings_other_apps_epictodolist_description),
                )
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
}

@Preview(locale = "en")
@Preview(locale = "ru")
@Composable
private fun SettingsOtherAppsSectionPreview() {
    PreviewTheme {
        SettingsOtherAppsSection()
    }
}
