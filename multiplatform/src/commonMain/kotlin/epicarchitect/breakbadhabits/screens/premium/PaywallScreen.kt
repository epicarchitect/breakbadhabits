@file:Suppress("MagicNumber")

package epicarchitect.breakbadhabits.screens.premium

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.tooling.preview.Preview
import epicarchitect.breakbadhabits.infrastructure.AppBuildConfig
import epicarchitect.breakbadhabits.infrastructure.AppPlatform
import epicarchitect.breakbadhabits.infrastructure.premiumStore
import epicarchitect.breakbadhabits.premium.PremiumProduct
import epicarchitect.breakbadhabits.premium.PremiumProductId
import epicarchitect.breakbadhabits.premium.PremiumState
import epicarchitect.breakbadhabits.resources.Res
import epicarchitect.breakbadhabits.resources.paywall_purchase_pending_message
import epicarchitect.breakbadhabits.resources.paywall_purchase_pending_title
import epicarchitect.breakbadhabits.screens.root.LocalNavBackStack
import epicarchitect.breakbadhabits.uikit.PreviewTheme
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import org.jetbrains.compose.resources.stringResource

@Composable
fun PaywallScreen(modifier: Modifier = Modifier) {
    val state = rememberPaywallScreenState()
    val premiumState by premiumStore.premiumState.collectAsState()
    val isPremium = premiumState is PremiumState.Active
    val premiumLoaded = premiumState != PremiumState.Loading
    val navBackStack = LocalNavBackStack.current

    if (!premiumLoaded) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator()
        }
    } else {
        PaywallScreenContent(
            state = state,
            isPremium = isPremium,
            platform = AppBuildConfig.platform,
            onClose = { navBackStack.removeLastOrNull() },
            modifier = modifier,
        )
    }
}

@Composable
internal fun PaywallScreenContent(
    state: PaywallScreenState,
    isPremium: Boolean,
    platform: AppPlatform,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val contentAlpha = rememberPaywallContentAlpha(
        isPremium = isPremium,
        restoreFlowActive = state.restoreFlowActive,
        onClose = onClose,
    )

    if (isPremium && !state.restoreFlowActive) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(scheme.background),
        )
    } else {
        PaywallScreenBody(
            state = state,
            platform = platform,
            contentAlpha = contentAlpha,
            onClose = onClose,
            modifier = modifier,
        )
        state.restoreOutcome?.let { outcome ->
            PaywallRestoreResultDialog(
                outcome = outcome,
                onDismiss = state::dismissRestoreOutcome,
            )
        }
        (state.actionState as? PaywallActionState.Failed)?.let { failed ->
            PaywallPurchaseErrorDialog(
                failure = failed.failure,
                versionName = AppBuildConfig.versionName,
                onDismiss = state::dismissPurchaseError,
            )
        }
        if (state.purchasePendingDialogVisible) {
            PaywallAlertDialog(
                title = stringResource(Res.string.paywall_purchase_pending_title),
                message = stringResource(Res.string.paywall_purchase_pending_message),
                onDismiss = state::dismissPurchasePending,
                details = null,
            )
        }
    }
}

@Composable
private fun rememberPaywallContentAlpha(
    isPremium: Boolean,
    restoreFlowActive: Boolean,
    onClose: () -> Unit,
): Float {
    val inspectionMode = LocalInspectionMode.current
    var contentVisible by remember { mutableStateOf(inspectionMode) }
    val contentAlpha by animateFloatAsState(
        targetValue = if (contentVisible || inspectionMode) 1f else 0f,
        animationSpec = tween(
            durationMillis = 280,
            easing = FastOutSlowInEasing,
        ),
        label = "paywallContentAlpha",
    )
    val currentOnClose by rememberUpdatedState(onClose)

    LaunchedEffect(Unit) {
        contentVisible = true
    }

    LaunchedEffect(isPremium, restoreFlowActive) {
        if (isPremium && !restoreFlowActive) currentOnClose()
    }

    return contentAlpha
}

internal fun PaywallActionState.isInProgress() =
    this is PaywallActionState.Purchasing || this is PaywallActionState.Pending

internal fun paywallContentTransition() = fadeIn(
    animationSpec = tween(
        durationMillis = 240,
        easing = FastOutSlowInEasing,
    ),
) togetherWith fadeOut(animationSpec = tween(durationMillis = 140))

@Composable
private fun PreviewPaywall(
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
        PaywallScreenContent(
            state = state,
            isPremium = false,
            platform = platform,
            onClose = {},
        )
    }
}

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
