package epicarchitect.breakbadhabits.appupdate

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import epicarchitect.breakbadhabits.resources.Res
import epicarchitect.breakbadhabits.resources.update_available_title
import epicarchitect.breakbadhabits.uikit.PreviewTheme
import epicarchitect.breakbadhabits.url.RUSTORE_APP_URL
import epicarchitect.breakbadhabits.url.openUrl
import org.jetbrains.compose.resources.stringResource

@Composable
fun AppUpdateOfferCard(
    modifier: Modifier
) {
    Card(modifier = modifier) {
        ListItem(
            modifier = Modifier.clickable {
                openUrl(RUSTORE_APP_URL)
            },
            leadingContent = {
                Icon(
                    imageVector = Icons.Filled.SystemUpdate,
                    contentDescription = null
                )
            },
            content = {
                Text(text = stringResource(Res.string.update_available_title))
            },
            trailingContent = {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        )
    }
}

@Preview(widthDp = 360, heightDp = 120, name = "AppUpdateOfferCard")
@Composable
private fun AppUpdateOfferCardPreview() {
    PreviewTheme {
        AppUpdateOfferCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        )
    }
}
