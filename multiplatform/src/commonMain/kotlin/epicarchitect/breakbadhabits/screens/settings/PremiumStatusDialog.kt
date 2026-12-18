package epicarchitect.breakbadhabits.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import epicarchitect.breakbadhabits.database.PremiumStatus
import epicarchitect.breakbadhabits.format.formatted
import epicarchitect.breakbadhabits.infrastructure.AppTimeZone
import epicarchitect.breakbadhabits.premium.isRuStoreInstalled
import epicarchitect.breakbadhabits.resources.Res
import epicarchitect.breakbadhabits.resources.common_ok
import epicarchitect.breakbadhabits.resources.settings_premium_active_forever
import epicarchitect.breakbadhabits.resources.settings_premium_lifetime_title
import epicarchitect.breakbadhabits.resources.settings_premium_link_payment_history
import epicarchitect.breakbadhabits.resources.settings_premium_link_subscriptions
import epicarchitect.breakbadhabits.resources.settings_premium_manage_active_until
import epicarchitect.breakbadhabits.resources.settings_premium_manage_instructions
import epicarchitect.breakbadhabits.resources.settings_premium_manage_lifetime_instructions
import epicarchitect.breakbadhabits.resources.settings_premium_manage_title
import epicarchitect.breakbadhabits.uikit.PreviewTheme
import epicarchitect.breakbadhabits.url.RuStorePaymentHistoryUrl
import epicarchitect.breakbadhabits.url.RuStoreSubscriptionsUrl
import epicarchitect.breakbadhabits.url.openUrl
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Clock
import kotlin.time.Instant

internal fun Instant.isLifetimePurchase() = epochSeconds >= Instant.DISTANT_FUTURE.epochSeconds

@Composable
internal fun PremiumStatusDialog(
    premiumStatus: PremiumStatus,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(
                    if (premiumStatus.expiresAt.isLifetimePurchase()) {
                        Res.string.settings_premium_lifetime_title
                    } else {
                        Res.string.settings_premium_manage_title
                    },
                ),
            )
        },
        text = {
            PremiumStatusDialogContent(premiumStatus = premiumStatus)
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(Res.string.common_ok))
            }
        },
    )
}

@Composable
private fun PremiumStatusDialogContent(premiumStatus: PremiumStatus) {
    val isLifetime = premiumStatus.expiresAt.isLifetimePurchase()
    val inspectionMode = LocalInspectionMode.current
    // Links open only when RuStore is installed, so check the device rather than the build's target store.
    val ruStoreInstalled = remember(inspectionMode) {
        inspectionMode || isRuStoreInstalled()
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(text = purchaseStatusLabel(premiumStatus = premiumStatus))
        Text(
            text = instructions(
                isLifetime = isLifetime,
                ruStoreInstalled = ruStoreInstalled,
            ),
        )
    }
}

@Composable
private fun purchaseStatusLabel(premiumStatus: PremiumStatus) = if (premiumStatus.expiresAt.isLifetimePurchase()) {
    stringResource(Res.string.settings_premium_active_forever)
} else {
    stringResource(
        Res.string.settings_premium_manage_active_until,
        premiumStatus.expiresAt.toLocalDateTime(AppTimeZone).date.formatted(),
    )
}

@Composable
private fun instructions(
    isLifetime: Boolean,
    ruStoreInstalled: Boolean,
): AnnotatedString = if (isLifetime) {
    instructionsWithLink(
        text = stringResource(Res.string.settings_premium_manage_lifetime_instructions),
        linkText = if (ruStoreInstalled) {
            stringResource(Res.string.settings_premium_link_payment_history)
        } else {
            null
        },
        url = RuStorePaymentHistoryUrl,
    )
} else {
    instructionsWithLink(
        text = stringResource(Res.string.settings_premium_manage_instructions),
        linkText = if (ruStoreInstalled) {
            stringResource(Res.string.settings_premium_link_subscriptions)
        } else {
            null
        },
        url = RuStoreSubscriptionsUrl,
    )
}

@Composable
private fun instructionsWithLink(
    text: String,
    linkText: String?,
    url: String,
): AnnotatedString {
    val linkStart = linkText?.let { text.lastIndexOf(it) } ?: -1
    val linkStyle = TextLinkStyles(
        SpanStyle(
            color = MaterialTheme.colorScheme.primary,
            textDecoration = TextDecoration.Underline,
        ),
    )

    return buildAnnotatedString {
        if (linkText == null || linkStart < 0) {
            append(text)
        } else {
            append(text.take(linkStart))
            withLink(
                LinkAnnotation.Clickable(
                    tag = "ruStoreLink",
                    styles = linkStyle,
                    linkInteractionListener = { openUrl(url) },
                ),
            ) {
                append(linkText)
            }
            append(text.drop(linkStart + linkText.length))
        }
    }
}

@Preview(locale = "en")
@Preview(locale = "ru")
@Composable
private fun PremiumStatusContentPreview() {
    PreviewTheme {
        PremiumStatusDialogCard(
            premiumStatus = PremiumStatus(expiresAt = Clock.System.now()),
        )
    }
}

@Preview(locale = "en")
@Preview(locale = "ru")
@Composable
private fun PremiumStatusLifetimePreview() {
    PreviewTheme {
        PremiumStatusDialogCard(
            premiumStatus = PremiumStatus(expiresAt = Instant.DISTANT_FUTURE),
        )
    }
}

@Composable
private fun PremiumStatusDialogCard(premiumStatus: PremiumStatus) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 6.dp,
    ) {
        Box(modifier = Modifier.padding(24.dp)) {
            PremiumStatusDialogContent(premiumStatus = premiumStatus)
        }
    }
}
