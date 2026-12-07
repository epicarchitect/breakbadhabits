@file:Suppress("MagicNumber")

package epicarchitect.breakbadhabits.screens.premium

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.tooling.preview.Preview
import epicarchitect.breakbadhabits.infrastructure.AppPlatform
import epicarchitect.breakbadhabits.premium.PremiumProductId
import kotlinx.collections.immutable.persistentListOf

@Preview(widthDp = 412, heightDp = 915, name = "Paywall trial")
@Preview(widthDp = 412, heightDp = 915, name = "Paywall trial RU", locale = "ru")
@Composable
private fun PaywallTrialPreview() {
    PreviewPaywall(
        initialState = PaywallProductsState.Loaded(previewTrialProducts),
        selectedProduct = PremiumProductId.Month,
        products = previewTrialProducts,
        purchasesAvailable = true,
        platform = AppPlatform.Android,
    )
}

@Preview(widthDp = 412, heightDp = 915, name = "Paywall promo")
@Preview(widthDp = 412, heightDp = 915, name = "Paywall promo RU", locale = "ru")
@Composable
private fun PaywallPromoPreview() {
    PreviewPaywall(
        initialState = PaywallProductsState.Loaded(previewPromoProducts),
        selectedProduct = PremiumProductId.Month,
        products = previewPromoProducts,
        purchasesAvailable = true,
        platform = AppPlatform.Android,
    )
}

@Preview(widthDp = 412, heightDp = 915, name = "Paywall intro")
@Preview(widthDp = 412, heightDp = 915, name = "Paywall intro RU", locale = "ru")
@Composable
private fun PaywallIntroPreview() {
    PreviewPaywall(
        initialState = PaywallProductsState.Loaded(previewIntroProducts),
        selectedProduct = PremiumProductId.Month,
        products = previewIntroProducts,
        purchasesAvailable = true,
        platform = AppPlatform.Android,
    )
}

@Preview(widthDp = 412, heightDp = 915, name = "Paywall loading")
@Preview(widthDp = 412, heightDp = 915, name = "Paywall loading RU", locale = "ru")
@Composable
private fun PaywallLoadingPreview() {
    PreviewPaywall(
        initialState = PaywallProductsState.Loading,
        selectedProduct = null,
        products = persistentListOf(),
        purchasesAvailable = true,
        platform = AppPlatform.Android,
    )
}

@Preview(widthDp = 412, heightDp = 915, name = "Paywall error")
@Preview(widthDp = 412, heightDp = 915, name = "Paywall error RU", locale = "ru")
@Composable
private fun PaywallErrorPreview() {
    PreviewPaywall(
        initialState = PaywallProductsState.Error,
        selectedProduct = null,
        products = persistentListOf(),
        purchasesAvailable = true,
        platform = AppPlatform.Android,
    )
}

@Preview(widthDp = 412, heightDp = 915, name = "Paywall google play")
@Preview(widthDp = 412, heightDp = 915, name = "Paywall google play RU", locale = "ru")
@Composable
private fun PaywallGooglePlayPreview() {
    PreviewPaywall(
        initialState = PaywallProductsState.Loaded(previewTrialProducts),
        selectedProduct = PremiumProductId.Year,
        products = previewTrialProducts,
        purchasesAvailable = false,
        platform = AppPlatform.Android,
    )
}

@Preview(widthDp = 412, heightDp = 915, name = "Paywall iOS")
@Preview(widthDp = 412, heightDp = 915, name = "Paywall iOS RU", locale = "ru")
@Composable
private fun PaywallIosPreview() {
    PreviewPaywall(
        initialState = PaywallProductsState.Loaded(previewTrialProducts),
        selectedProduct = null,
        products = previewTrialProducts,
        purchasesAvailable = false,
        platform = AppPlatform.Ios,
    )
}

@Preview(widthDp = 891, heightDp = 412, name = "Paywall landscape")
@Preview(widthDp = 891, heightDp = 412, name = "Paywall landscape RU", locale = "ru")
@Composable
private fun PaywallLandscapePreview() {
    PreviewPaywall(
        initialState = PaywallProductsState.Loaded(previewPromoProducts),
        selectedProduct = PremiumProductId.Month,
        products = previewPromoProducts,
        purchasesAvailable = true,
        platform = AppPlatform.Android,
    )
}

@Preview(widthDp = 412, heightDp = 915, name = "Paywall 2x", fontScale = 2f)
@Preview(widthDp = 412, heightDp = 915, name = "Paywall 2x RU", locale = "ru", fontScale = 2f)
@Composable
private fun PaywallLargeFontPreview() {
    PreviewPaywall(
        initialState = PaywallProductsState.Loaded(previewPromoProducts),
        selectedProduct = PremiumProductId.Month,
        products = previewPromoProducts,
        purchasesAvailable = true,
        platform = AppPlatform.Android,
    )
}
