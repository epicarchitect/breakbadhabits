@file:Suppress("MagicNumber")

package epicarchitect.breakbadhabits.screens.premium

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import epicarchitect.breakbadhabits.infrastructure.AppPlatform
import epicarchitect.breakbadhabits.infrastructure.premiumStore
import epicarchitect.breakbadhabits.premium.PremiumProduct
import epicarchitect.breakbadhabits.premium.PremiumProductId
import epicarchitect.breakbadhabits.uikit.PreviewTheme
import kotlinx.collections.immutable.ImmutableList

@Composable
private fun PaywallScreenPreview(
    state: PaywallScreenState,
    platform: AppPlatform,
) {
    PaywallScreenContent(
        state = state,
        isPremium = false,
        platform = platform,
        onClose = {},
    )
}

@Composable
internal fun PreviewPaywall(
    initialState: PaywallProductsState,
    selectedProduct: PremiumProductId?,
    products: ImmutableList<PremiumProduct>,
    purchasesAvailable: Boolean,
    platform: AppPlatform,
) {
    val coroutineScope = rememberCoroutineScope()
    val state = remember(initialState, products, selectedProduct, purchasesAvailable) {
        PaywallScreenState(
            premiumStore = PreviewPremiumStore(
                products = products,
                purchasesAvailable = purchasesAvailable,
            ),
            coroutineScope = coroutineScope,
            initialProductsState = initialState,
        )
    }

    LaunchedEffect(state, selectedProduct) {
        selectedProduct?.let(state::selectProduct)
    }

    PreviewTheme {
        PaywallScreenPreview(state = state, platform = platform)
    }
}
