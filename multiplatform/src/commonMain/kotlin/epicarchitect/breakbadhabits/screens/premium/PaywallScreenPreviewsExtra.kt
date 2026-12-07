@file:Suppress("MagicNumber")

package epicarchitect.breakbadhabits.screens.premium

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import epicarchitect.breakbadhabits.infrastructure.AppPlatform
import epicarchitect.breakbadhabits.premium.PremiumProductId
import epicarchitect.breakbadhabits.premium.PurchaseFailure
import epicarchitect.breakbadhabits.premium.PurchaseFailureReason
import epicarchitect.breakbadhabits.premium.RestoreFailureReason
import epicarchitect.breakbadhabits.premium.RestoreOutcome
import epicarchitect.breakbadhabits.resources.Res
import epicarchitect.breakbadhabits.resources.paywall_trial_badge
import epicarchitect.breakbadhabits.uikit.PreviewTheme
import org.jetbrains.compose.resources.pluralStringResource

@Preview(widthDp = 412, heightDp = 915, name = "Paywall year promo")
@Preview(widthDp = 412, heightDp = 915, name = "Paywall year promo RU", locale = "ru")
@Composable
private fun PaywallYearPromoPreview() {
    PreviewPaywall(
        initialState = PaywallProductsState.Loaded(previewYearPromoProducts),
        selectedProduct = PremiumProductId.Year,
        products = previewYearPromoProducts,
        purchasesAvailable = true,
        platform = AppPlatform.Android,
    )
}

@Preview(widthDp = 412, heightDp = 915, name = "Paywall lifetime promo")
@Preview(widthDp = 412, heightDp = 915, name = "Paywall lifetime promo RU", locale = "ru")
@Composable
private fun PaywallLifetimePromoPreview() {
    PreviewPaywall(
        initialState = PaywallProductsState.Loaded(previewLifetimePromoProducts),
        selectedProduct = PremiumProductId.Lifetime,
        products = previewLifetimePromoProducts,
        purchasesAvailable = true,
        platform = AppPlatform.Android,
    )
}

@Preview(widthDp = 360, heightDp = 420, name = "Paywall plurals EN", locale = "en")
@Preview(widthDp = 360, heightDp = 420, name = "Paywall plurals RU", locale = "ru")
@Composable
private fun PaywallTrialPluralPreview() {
    PreviewTheme {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            listOf(1, 2, 3, 4, 5, 11, 21, 22, 25).forEach { count ->
                Text(
                    text = pluralStringResource(
                        Res.plurals.paywall_trial_badge,
                        count,
                        count,
                    ),
                )
            }
        }
    }
}

@Preview(widthDp = 412, heightDp = 80, name = "Paywall footer shimmer")
@Preview(widthDp = 412, heightDp = 80, name = "Paywall footer shimmer RU", locale = "ru")
@Composable
private fun PaywallFooterShimmerPreview() {
    PreviewTheme {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
        ) {
            PaywallFooterShimmer()
        }
    }
}

@Preview(widthDp = 400, heightDp = 620, name = "Paywall purchase error")
@Preview(widthDp = 400, heightDp = 620, name = "Paywall purchase error RU", locale = "ru")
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
            versionName = "5.0.4",
            onDismiss = {},
        )
    }
}

@Preview(widthDp = 360, heightDp = 260, name = "Paywall restore success")
@Preview(widthDp = 360, heightDp = 260, name = "Paywall restore success RU", locale = "ru")
@Composable
private fun PaywallRestoreSuccessPreview() {
    PreviewTheme {
        PaywallRestoreResultDialog(
            outcome = RestoreOutcome.Success,
            onDismiss = {},
        )
    }
}

@Preview(widthDp = 360, heightDp = 260, name = "Paywall restore failed")
@Preview(widthDp = 360, heightDp = 260, name = "Paywall restore failed RU", locale = "ru")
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

@Preview(widthDp = 800, heightDp = 900, name = "Paywall tablet")
@Preview(widthDp = 800, heightDp = 900, name = "Paywall tablet RU", locale = "ru")
@Composable
private fun PaywallTabletPreview() {
    PreviewPaywall(
        initialState = PaywallProductsState.Loaded(previewPromoProducts),
        selectedProduct = PremiumProductId.Month,
        products = previewPromoProducts,
        purchasesAvailable = true,
        platform = AppPlatform.Android,
    )
}
