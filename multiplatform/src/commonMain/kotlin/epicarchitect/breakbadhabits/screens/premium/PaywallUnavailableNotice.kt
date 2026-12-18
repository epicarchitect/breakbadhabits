package epicarchitect.breakbadhabits.screens.premium

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import epicarchitect.breakbadhabits.infrastructure.AppBuildConfig
import epicarchitect.breakbadhabits.infrastructure.TargetStore
import epicarchitect.breakbadhabits.resources.Res
import epicarchitect.breakbadhabits.resources.paywall_support_email
import epicarchitect.breakbadhabits.resources.paywall_unavailable_message
import epicarchitect.breakbadhabits.resources.paywall_unavailable_title
import epicarchitect.breakbadhabits.url.SupportEmail
import epicarchitect.breakbadhabits.url.openUrl
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun PaywallUnavailableNotice() {
    val scheme = MaterialTheme.colorScheme
    val shape = MaterialTheme.shapes.large

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                brush = Brush.linearGradient(
                    colors = listOf(
                        scheme.primary.copy(alpha = 0.16f),
                        scheme.onSurface.copy(alpha = 0.035f),
                    ),
                ),
                shape = shape,
            )
            .border(
                border = BorderStroke(
                    width = 1.dp,
                    color = scheme.primary.copy(alpha = 0.30f),
                ),
                shape = shape,
            )
            .padding(horizontal = 16.dp, vertical = 18.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            PaywallNoticeIcon()
            Spacer(Modifier.height(12.dp))
            Text(
                text = stringResource(Res.string.paywall_unavailable_title),
                color = scheme.onBackground,
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = stringResource(
                    Res.string.paywall_unavailable_message,
                    AppBuildConfig.targetStore.displayName(),
                ),
                color = scheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(12.dp))
            PaywallSupportLink()
        }
    }
}

private fun TargetStore.displayName(): String = when (this) {
    TargetStore.GooglePlay -> "Google Play"
    TargetStore.RuStore -> "RuStore"
    TargetStore.AppleStore -> "Apple App Store"
}

@Composable
private fun PaywallNoticeIcon() {
    val scheme = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .size(52.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(scheme.primary.copy(alpha = 0.12f)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            modifier = Modifier.size(27.dp),
            imageVector = Icons.Filled.Info,
            contentDescription = null,
            tint = scheme.primary,
        )
    }
}

@Composable
private fun PaywallSupportLink() {
    val scheme = MaterialTheme.colorScheme
    Text(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable { openUrl("mailto:$SupportEmail") }
            .padding(horizontal = 6.dp, vertical = 4.dp),
        text = stringResource(Res.string.paywall_support_email, SupportEmail),
        color = scheme.primary,
        style = MaterialTheme.typography.labelLarge,
        textAlign = TextAlign.Center,
        textDecoration = TextDecoration.Underline,
    )
}
