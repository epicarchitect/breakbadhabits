package epicarchitect.breakbadhabits.screens.premium

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withLink
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import epicarchitect.breakbadhabits.infrastructure.AppBuildConfig
import epicarchitect.breakbadhabits.premium.PurchaseFailure
import epicarchitect.breakbadhabits.premium.PurchaseFailureReason
import epicarchitect.breakbadhabits.premium.RestoreFailureReason
import epicarchitect.breakbadhabits.premium.RestoreOutcome
import epicarchitect.breakbadhabits.premium.isRuStoreInstalled
import epicarchitect.breakbadhabits.resources.Res
import epicarchitect.breakbadhabits.resources.common_ok
import epicarchitect.breakbadhabits.resources.paywall_purchase_error
import epicarchitect.breakbadhabits.resources.paywall_purchase_error_already_active
import epicarchitect.breakbadhabits.resources.paywall_purchase_error_blocked
import epicarchitect.breakbadhabits.resources.paywall_purchase_error_code
import epicarchitect.breakbadhabits.resources.paywall_purchase_error_invoice_id
import epicarchitect.breakbadhabits.resources.paywall_purchase_error_network
import epicarchitect.breakbadhabits.resources.paywall_purchase_error_no_payment_method
import epicarchitect.breakbadhabits.resources.paywall_purchase_error_order_id
import epicarchitect.breakbadhabits.resources.paywall_purchase_error_payment_declined
import epicarchitect.breakbadhabits.resources.paywall_purchase_error_payment_system
import epicarchitect.breakbadhabits.resources.paywall_purchase_error_product
import epicarchitect.breakbadhabits.resources.paywall_purchase_error_purchase_id
import epicarchitect.breakbadhabits.resources.paywall_purchase_error_sign_in
import epicarchitect.breakbadhabits.resources.paywall_purchase_error_support
import epicarchitect.breakbadhabits.resources.paywall_purchase_error_technical
import epicarchitect.breakbadhabits.resources.paywall_purchase_error_title
import epicarchitect.breakbadhabits.resources.paywall_purchase_error_unavailable
import epicarchitect.breakbadhabits.resources.paywall_purchase_error_version
import epicarchitect.breakbadhabits.resources.paywall_purchase_pending_instructions
import epicarchitect.breakbadhabits.resources.paywall_purchase_pending_message
import epicarchitect.breakbadhabits.resources.paywall_purchase_pending_title
import epicarchitect.breakbadhabits.resources.paywall_purchase_success_message
import epicarchitect.breakbadhabits.resources.paywall_purchase_success_title
import epicarchitect.breakbadhabits.resources.paywall_purchase_waiting_message
import epicarchitect.breakbadhabits.resources.paywall_purchase_waiting_title
import epicarchitect.breakbadhabits.resources.paywall_restore_failed_title
import epicarchitect.breakbadhabits.resources.paywall_restore_no_purchases
import epicarchitect.breakbadhabits.resources.paywall_restore_store_error
import epicarchitect.breakbadhabits.resources.paywall_restore_success_message
import epicarchitect.breakbadhabits.resources.paywall_restore_success_title
import epicarchitect.breakbadhabits.resources.paywall_technical_details_hide
import epicarchitect.breakbadhabits.resources.paywall_technical_details_show
import epicarchitect.breakbadhabits.resources.settings_premium_link_payment_history
import epicarchitect.breakbadhabits.resources.settings_premium_link_subscriptions
import epicarchitect.breakbadhabits.uikit.Dialog
import epicarchitect.breakbadhabits.uikit.PreviewTheme
import epicarchitect.breakbadhabits.url.RuStorePaymentHistoryUrl
import epicarchitect.breakbadhabits.url.RuStoreSubscriptionsUrl
import epicarchitect.breakbadhabits.url.openUrl
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun PaywallPurchaseDialog(
    state: PaywallActionState,
    onDismiss: () -> Unit,
) {
    when (state) {
        PaywallActionState.Purchasing -> Dialog(onDismiss = {}) {
            PaywallPurchaseDialogContent(
                title = stringResource(Res.string.paywall_purchase_waiting_title),
                message = stringResource(Res.string.paywall_purchase_waiting_message),
                instructions = null,
                loading = true,
                onDismiss = null,
            )
        }

        PaywallActionState.Confirmed -> Dialog(onDismiss = onDismiss) {
            PaywallPurchaseDialogContent(
                title = stringResource(Res.string.paywall_purchase_success_title),
                message = stringResource(Res.string.paywall_purchase_success_message),
                instructions = null,
                loading = false,
                onDismiss = onDismiss,
            )
        }

        PaywallActionState.Pending -> Dialog(onDismiss = onDismiss) {
            PaywallPurchaseDialogContent(
                title = stringResource(Res.string.paywall_purchase_pending_title),
                message = stringResource(Res.string.paywall_purchase_pending_message),
                instructions = pendingInstructions(),
                loading = false,
                onDismiss = onDismiss,
            )
        }

        PaywallActionState.Idle, is PaywallActionState.Failed -> Unit
    }
}

@Composable
private fun PaywallPurchaseDialogContent(
    title: String,
    message: String,
    instructions: AnnotatedString?,
    loading: Boolean,
    onDismiss: (() -> Unit)?,
) {
    Column(Modifier.padding(18.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
        )
        Spacer(Modifier.height(8.dp))
        if (loading) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    strokeWidth = 2.dp,
                )
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        } else {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        instructions?.let {
            Spacer(Modifier.height(12.dp))
            Text(
                text = it,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        if (onDismiss != null) {
            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                Button(onClick = onDismiss) {
                    Text(stringResource(Res.string.common_ok))
                }
            }
        }
    }
}

@Composable
private fun pendingInstructions(): AnnotatedString {
    val text = stringResource(Res.string.paywall_purchase_pending_instructions)
    val subscriptions = stringResource(Res.string.settings_premium_link_subscriptions)
    val paymentHistory = stringResource(Res.string.settings_premium_link_payment_history)
    val inspectionMode = LocalInspectionMode.current
    // Links open only when RuStore is installed, so check the device rather than the build's target store.
    val ruStoreInstalled = remember(inspectionMode) {
        inspectionMode || isRuStoreInstalled()
    }
    val links = if (ruStoreInstalled) {
        listOf(
            subscriptions to RuStoreSubscriptionsUrl,
            paymentHistory to RuStorePaymentHistoryUrl,
        )
            .mapNotNull { (label, url) ->
                text.indexOf(label).takeIf { it >= 0 }?.let {
                    Triple(first = label, second = url, third = it)
                }
            }
            .sortedBy { it.third }
    } else {
        emptyList()
    }
    val linkStyle = TextLinkStyles(
        SpanStyle(
            color = MaterialTheme.colorScheme.primary,
            textDecoration = TextDecoration.Underline,
        ),
    )
    return buildAnnotatedString {
        if (links.isEmpty()) {
            append(text)
        } else {
            var cursor = 0
            links.forEach { (label, url, start) ->
                append(text.substring(startIndex = cursor, endIndex = start))
                withLink(
                    LinkAnnotation.Clickable(
                        tag = url,
                        styles = linkStyle,
                        linkInteractionListener = { openUrl(url) },
                    ),
                ) {
                    append(label)
                }
                cursor = start + label.length
            }
            append(text.substring(cursor))
        }
    }
}

@Preview(locale = "en")
@Preview(locale = "ru")
@Composable
private fun PaywallPurchaseWaitingPreview() {
    PreviewTheme {
        PaywallPurchaseDialog(state = PaywallActionState.Purchasing, onDismiss = {})
    }
}

@Preview(locale = "en")
@Preview(locale = "ru")
@Composable
private fun PaywallPurchaseSuccessPreview() {
    PreviewTheme {
        PaywallPurchaseDialog(state = PaywallActionState.Confirmed, onDismiss = {})
    }
}

@Preview(locale = "en")
@Preview(locale = "ru")
@Composable
private fun PaywallPurchasePendingPreview() {
    PreviewTheme {
        PaywallPurchaseDialog(state = PaywallActionState.Pending, onDismiss = {})
    }
}

@Composable
internal fun PaywallRestoreResultDialog(
    outcome: RestoreOutcome,
    onDismiss: () -> Unit,
) {
    val title = when (outcome) {
        RestoreOutcome.Success -> stringResource(Res.string.paywall_restore_success_title)
        is RestoreOutcome.Failed -> stringResource(Res.string.paywall_restore_failed_title)
    }
    val message = when (outcome) {
        RestoreOutcome.Success -> stringResource(Res.string.paywall_restore_success_message)

        is RestoreOutcome.Failed -> when (outcome.reason) {
            RestoreFailureReason.NoPurchases ->
                stringResource(Res.string.paywall_restore_no_purchases)

            RestoreFailureReason.StoreError ->
                stringResource(Res.string.paywall_restore_store_error)
        }
    }
    val storeErrorDetails = (outcome as? RestoreOutcome.Failed)
        ?.takeIf { it.reason == RestoreFailureReason.StoreError }
        ?.details
        ?.takeIf { it.isNotBlank() }
    PaywallAlertDialog(
        title = title,
        message = message,
        onDismiss = onDismiss,
        details = storeErrorDetails?.let { details ->
            {
                PaywallTechnicalDetails(
                    rows = persistentListOf(
                        stringResource(Res.string.paywall_purchase_error_technical) to details,
                    ),
                )
            }
        },
    )
}

@Preview(locale = "en")
@Preview(locale = "ru")
@Composable
private fun PaywallRestoreSuccessPreview() {
    PreviewTheme {
        PaywallRestoreResultDialog(
            outcome = RestoreOutcome.Success,
            onDismiss = {},
        )
    }
}

@Preview(locale = "en")
@Preview(locale = "ru")
@Composable
private fun PaywallRestoreFailedPreview() {
    PreviewTheme {
        PaywallRestoreResultDialog(
            outcome = RestoreOutcome.Failed(
                reason = RestoreFailureReason.StoreError,
                details = "Network timeout",
            ),
            onDismiss = {},
        )
    }
}

@Composable
internal fun PaywallPurchaseErrorDialog(
    failure: PurchaseFailure,
    onDismiss: () -> Unit,
) {
    val productLabel = stringResource(Res.string.paywall_purchase_error_product)
    val purchaseLabel = stringResource(Res.string.paywall_purchase_error_purchase_id)
    val orderLabel = stringResource(Res.string.paywall_purchase_error_order_id)
    val invoiceLabel = stringResource(Res.string.paywall_purchase_error_invoice_id)
    val codeLabel = stringResource(Res.string.paywall_purchase_error_code)
    val technicalLabel = stringResource(Res.string.paywall_purchase_error_technical)
    val versionLabel = stringResource(Res.string.paywall_purchase_error_version)
    val rows = buildList {
        failure.productId?.takeIf { it.isNotBlank() }?.let { add(productLabel to it) }
        failure.purchaseId?.takeIf { it.isNotBlank() }?.let { add(purchaseLabel to it) }
        failure.orderId?.takeIf { it.isNotBlank() }?.let { add(orderLabel to it) }
        failure.invoiceId?.takeIf { it.isNotBlank() }?.let { add(invoiceLabel to it) }
        failure.errorCode?.takeIf { it.isNotBlank() }?.let { add(codeLabel to it) }
        failure.technicalMessage?.takeIf { it.isNotBlank() }?.let { add(technicalLabel to it) }
        AppBuildConfig.versionName.takeIf { it.isNotBlank() }?.let { add(versionLabel to it) }
    }
    PaywallAlertDialog(
        title = stringResource(Res.string.paywall_purchase_error_title),
        message = stringResource(failure.reason.messageResource()),
        onDismiss = onDismiss,
        details = if (rows.isEmpty()) {
            null
        } else {
            { PaywallTechnicalDetails(rows = rows.toImmutableList()) }
        },
    )
}

@Preview(locale = "en")
@Preview(locale = "ru")
@Composable
private fun PaywallPurchaseErrorPreview() {
    PreviewTheme {
        PaywallPurchaseErrorDialog(
            failure = PurchaseFailure(
                reason = PurchaseFailureReason.PaymentDeclined,
                productId = "premium_year",
                purchaseId = "purchase-8f3c2a",
                orderId = "order-4d21b7",
                invoiceId = "invoice-91a0c5",
                errorCode = "PAYMENT_DECLINED",
                technicalMessage = "The payment was declined by the issuer.",
            ),
            onDismiss = {},
        )
    }
}

@Composable
private fun PaywallTechnicalDetails(rows: ImmutableList<Pair<String, String>>) {
    var expanded by remember { mutableStateOf(false) }
    Column {
        TextButton(
            modifier = Modifier.padding(top = 8.dp),
            contentPadding = PaddingValues(0.dp),
            onClick = { expanded = !expanded },
        ) {
            Text(
                text = stringResource(
                    if (expanded) {
                        Res.string.paywall_technical_details_hide
                    } else {
                        Res.string.paywall_technical_details_show
                    },
                ),
                style = MaterialTheme.typography.labelLarge,
            )
        }

        if (expanded) {
            PaywallTechnicalDetailsContent(rows)
        }
    }
}

@Composable
private fun PaywallTechnicalDetailsContent(rows: ImmutableList<Pair<String, String>>) {
    Column {
        HorizontalDivider(
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.60f),
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = stringResource(Res.string.paywall_purchase_error_support),
            style = MaterialTheme.typography.labelLarge,
        )
        Spacer(Modifier.height(6.dp))
        SelectionContainer {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                rows.forEach { (label, value) ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Text(
                            modifier = Modifier.width(88.dp),
                            text = label,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.labelSmall,
                        )
                        Text(
                            modifier = Modifier.weight(1f),
                            text = value,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Preview
@Composable
private fun PaywallTechnicalDetailsContentPreview() {
    PreviewTheme {
        PaywallTechnicalDetailsContent(
            rows = listOf(
                "Product" to "premium_year",
                "Purchase ID" to "purchase-8f3c2a",
                "Error code" to "PAYMENT_DECLINED",
                "Technical" to "The payment was declined by the issuer.",
            ).toImmutableList(),
        )
    }
}

private fun PurchaseFailureReason.messageResource() = when (this) {
    PurchaseFailureReason.Network -> Res.string.paywall_purchase_error_network
    PurchaseFailureReason.PaymentDeclined -> Res.string.paywall_purchase_error_payment_declined
    PurchaseFailureReason.Unavailable -> Res.string.paywall_purchase_error_unavailable
    PurchaseFailureReason.AlreadyActive -> Res.string.paywall_purchase_error_already_active
    PurchaseFailureReason.NoPaymentMethod -> Res.string.paywall_purchase_error_no_payment_method
    PurchaseFailureReason.SignInRequired -> Res.string.paywall_purchase_error_sign_in
    PurchaseFailureReason.Blocked -> Res.string.paywall_purchase_error_blocked
    PurchaseFailureReason.PaymentSystem -> Res.string.paywall_purchase_error_payment_system
    PurchaseFailureReason.Unknown -> Res.string.paywall_purchase_error
}

@Composable
internal fun PaywallAlertDialog(
    title: String,
    message: String,
    onDismiss: () -> Unit,
    details: (@Composable () -> Unit)?,
) {
    Dialog(onDismiss = onDismiss) {
        Column(Modifier.padding(18.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
            )
            details?.let {
                Spacer(Modifier.height(12.dp))
                it()
            }
            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                Button(onClick = onDismiss) {
                    Text(stringResource(Res.string.common_ok))
                }
            }
        }
    }
}
