package epicarchitect.breakbadhabits.screens.premium

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import epicarchitect.breakbadhabits.infrastructure.AppBuildConfig
import epicarchitect.breakbadhabits.infrastructure.AppPlatform
import epicarchitect.breakbadhabits.infrastructure.PremiumStore
import epicarchitect.breakbadhabits.premium.PremiumProduct
import epicarchitect.breakbadhabits.premium.PremiumProductId
import epicarchitect.breakbadhabits.premium.PremiumState
import epicarchitect.breakbadhabits.premium.PurchaseFailure
import epicarchitect.breakbadhabits.premium.PurchaseFailureReason
import epicarchitect.breakbadhabits.premium.RestoreFailureReason
import epicarchitect.breakbadhabits.premium.RestoreOutcome
import epicarchitect.breakbadhabits.resources.Res
import epicarchitect.breakbadhabits.resources.app_name
import epicarchitect.breakbadhabits.resources.common_ok
import epicarchitect.breakbadhabits.resources.paywall_app_icon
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
import epicarchitect.breakbadhabits.resources.paywall_purchase_pending_message
import epicarchitect.breakbadhabits.resources.paywall_purchase_pending_title
import epicarchitect.breakbadhabits.resources.paywall_restore_failed_title
import epicarchitect.breakbadhabits.resources.paywall_restore_no_purchases
import epicarchitect.breakbadhabits.resources.paywall_restore_store_error
import epicarchitect.breakbadhabits.resources.paywall_restore_success_message
import epicarchitect.breakbadhabits.resources.paywall_restore_success_title
import epicarchitect.breakbadhabits.resources.paywall_technical_details_hide
import epicarchitect.breakbadhabits.resources.paywall_technical_details_show
import epicarchitect.breakbadhabits.resources.paywall_trial_badge
import epicarchitect.breakbadhabits.screens.root.LocalNavBackStack
import epicarchitect.breakbadhabits.uikit.AdaptiveContent
import epicarchitect.breakbadhabits.uikit.AdaptiveContentWidth
import epicarchitect.breakbadhabits.uikit.Dialog
import epicarchitect.breakbadhabits.uikit.PremiumShimmerLabel
import epicarchitect.breakbadhabits.uikit.PreviewTheme
import epicarchitect.breakbadhabits.uikit.appGlow
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource


@Composable
fun PaywallScreen() {
    val state = rememberPaywallScreenState()
    val premiumState by PremiumStore.premiumState.collectAsState()
    val isPremium = premiumState is PremiumState.Active
    val premiumLoaded = premiumState != PremiumState.Loading
    val navBackStack = LocalNavBackStack.current

    if (!premiumLoaded) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator()
        }
        return
    }

    PaywallScreenContent(
        state = state,
        isPremium = isPremium,
        platform = AppBuildConfig.platform,
        onClose = { navBackStack.removeLastOrNull() }
    )
}

@Composable
private fun PaywallScreenPreview(
    state: PaywallScreenState,
    platform: AppPlatform
) {
    PaywallScreenContent(
        state = state,
        isPremium = false,
        platform = platform,
        onClose = {}
    )
}

@Composable
private fun PaywallScreenContent(
    state: PaywallScreenState,
    isPremium: Boolean,
    platform: AppPlatform,
    onClose: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val products = (state.productsState as? PaywallProductsState.Loaded)?.products.orEmpty()
    val selectedProduct = products.find { it.id == state.selectedProductId }
    val showCta = state.purchasesAvailable && selectedProduct != null
    val navigationBarBottom = WindowInsets.navigationBars
        .asPaddingValues()
        .calculateBottomPadding()
    val inspectionMode = LocalInspectionMode.current
    var contentVisible by remember { mutableStateOf(inspectionMode) }
    val contentAlpha by animateFloatAsState(
        targetValue = if (contentVisible || inspectionMode) 1f else 0f,
        animationSpec = tween(
            durationMillis = 280,
            easing = FastOutSlowInEasing
        ),
        label = "paywallContentAlpha"
    )

    LaunchedEffect(Unit) {
        contentVisible = true
    }

    LaunchedEffect(isPremium, state.restoreFlowActive) {
        if (isPremium && !state.restoreFlowActive) onClose()
    }

    if (isPremium && !state.restoreFlowActive) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(scheme.background)
        )
        return
    }

    AdaptiveContent(
        modifier = Modifier
            .fillMaxSize()
            .appGlow()
            .statusBarsPadding(),
        width = AdaptiveContentWidth.Reading
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
                .graphicsLayer { alpha = contentAlpha }
        ) {
            PaywallBrandHeader(onClose = onClose)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
            ) {
                PaywallFeatureList(
                    modifier = Modifier.fillMaxWidth()
                )
                PaywallPlans(
                    state = state,
                    platform = platform,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            PaywallCta(
                state = state,
                selectedProduct = selectedProduct,
                showCta = showCta
            )
            if (state.purchasesAvailable) {
                AnimatedContent(
                    targetState = state.productsState,
                    transitionSpec = { paywallContentTransition() },
                    contentAlignment = Alignment.TopCenter,
                    label = "paywallFooter"
                ) { productsState ->
                    when (productsState) {
                        PaywallProductsState.Loading -> PaywallFooterShimmer()
                        is PaywallProductsState.Loaded -> PaywallLegalFooter(state = state)
                        PaywallProductsState.Error -> Box(Modifier)
                    }
                }
            }
            Spacer(Modifier.height(20.dp + navigationBarBottom))
        }
    }
    state.restoreOutcome?.let { outcome ->
        PaywallRestoreResultDialog(
            outcome = outcome,
            onDismiss = state::dismissRestoreOutcome
        )
    }
    (state.actionState as? PaywallActionState.Failed)?.let { failed ->
        PaywallPurchaseErrorDialog(
            failure = failed.failure,
            versionName = AppBuildConfig.versionName,
            onDismiss = state::dismissPurchaseError
        )
    }
    if (state.purchasePendingDialogVisible) {
        PaywallAlertDialog(
            title = stringResource(Res.string.paywall_purchase_pending_title),
            message = stringResource(Res.string.paywall_purchase_pending_message),
            onDismiss = state::dismissPurchasePending,
            details = null
        )
    }
}

@Composable
private fun PaywallRestoreResultDialog(
    outcome: RestoreOutcome,
    onDismiss: () -> Unit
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
                    rows = listOf(
                        stringResource(Res.string.paywall_purchase_error_technical) to details
                    )
                )
            }
        }
    )
}

@Composable
private fun PaywallPurchaseErrorDialog(
    failure: PurchaseFailure,
    versionName: String,
    onDismiss: () -> Unit
) {
    PaywallAlertDialog(
        title = stringResource(Res.string.paywall_purchase_error_title),
        message = stringResource(failure.reason.messageResource()),
        onDismiss = onDismiss,
        details = { PaywallPurchaseErrorDetails(failure = failure, versionName = versionName) }
    )
}

@Composable
private fun PaywallPurchaseErrorDetails(
    failure: PurchaseFailure,
    versionName: String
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
        versionName.takeIf { it.isNotBlank() }?.let { add(versionLabel to it) }
    }
    PaywallTechnicalDetails(rows = rows)
}

@Composable
private fun PaywallTechnicalDetails(rows: List<Pair<String, String>>) {
    if (rows.isEmpty()) return

    var expanded by remember { mutableStateOf(false) }
    TextButton(
        modifier = Modifier.padding(top = 8.dp),
        contentPadding = PaddingValues(0.dp),
        onClick = { expanded = !expanded }
    ) {
        Text(
            text = stringResource(
                if (expanded) {
                    Res.string.paywall_technical_details_hide
                } else {
                    Res.string.paywall_technical_details_show
                }
            ),
            style = MaterialTheme.typography.labelLarge
        )
    }

    if (expanded) {
        HorizontalDivider(
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.60f)
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = stringResource(Res.string.paywall_purchase_error_support),
            style = MaterialTheme.typography.labelLarge
        )
        Spacer(Modifier.height(6.dp))
        SelectionContainer {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                rows.forEach { (label, value) ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Text(
                            modifier = Modifier.width(88.dp),
                            text = label,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.labelSmall
                        )
                        Text(
                            modifier = Modifier.weight(1f),
                            text = value,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PurchaseFailureReason.messageResource(): StringResource = when (this) {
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
private fun PaywallAlertDialog(
    title: String,
    message: String,
    onDismiss: () -> Unit,
    details: (@Composable () -> Unit)?
) {
    Dialog(onDismiss = onDismiss) {
        Column(Modifier.padding(18.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium
            )
            details?.let {
                Spacer(Modifier.height(12.dp))
                it()
            }
            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                Button(onClick = onDismiss) {
                    Text(stringResource(Res.string.common_ok))
                }
            }
        }
    }
}

@Composable
private fun PaywallCloseButton(
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    Box(
        modifier = modifier
            .size(40.dp)
            .clip(CircleShape)
            .clickable(onClick = onClose),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            modifier = Modifier.size(24.dp),
            imageVector = Icons.Filled.Close,
            contentDescription = null,
            tint = scheme.onBackground
        )
    }
}

@Composable
private fun PaywallBrandHeader(onClose: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val iconShape = MaterialTheme.shapes.medium
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Image(
            modifier = Modifier
                .size(44.dp)
                .clip(iconShape)
                .background(scheme.background)
                .border(
                    width = 1.dp,
                    color = scheme.onSurface.copy(alpha = 0.09f),
                    shape = iconShape
                ),
            painter = painterResource(Res.drawable.paywall_app_icon),
            contentDescription = null,
            contentScale = ContentScale.Crop
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = stringResource(Res.string.app_name),
                color = scheme.onBackground,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            PremiumShimmerLabel()
        }
        PaywallCloseButton(onClose = onClose)
    }
}

internal fun PaywallActionState.isInProgress() =
    this is PaywallActionState.Purchasing || this is PaywallActionState.Pending

internal fun paywallContentTransition() =
    fadeIn(
        animationSpec = tween(
            durationMillis = 240,
            easing = FastOutSlowInEasing
        )
    ) togetherWith fadeOut(animationSpec = tween(durationMillis = 140))

@Preview(widthDp = 412, heightDp = 915, name = "Paywall trial")
@Preview(widthDp = 412, heightDp = 915, name = "Paywall trial RU", locale = "ru")
@Composable
private fun PaywallTrialPreview() {
    PreviewPaywall(
        initialState = PaywallProductsState.Loaded(previewTrialProducts),
        selectedProduct = PremiumProductId.Month,
        products = previewTrialProducts,
        purchasesAvailable = true,
        platform = AppPlatform.Android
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
        platform = AppPlatform.Android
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
        platform = AppPlatform.Android
    )
}

@Preview(widthDp = 412, heightDp = 915, name = "Paywall loading")
@Preview(widthDp = 412, heightDp = 915, name = "Paywall loading RU", locale = "ru")
@Composable
private fun PaywallLoadingPreview() {
    PreviewPaywall(
        initialState = PaywallProductsState.Loading,
        selectedProduct = null,
        products = emptyList(),
        purchasesAvailable = true,
        platform = AppPlatform.Android
    )
}

@Preview(widthDp = 412, heightDp = 915, name = "Paywall error")
@Preview(widthDp = 412, heightDp = 915, name = "Paywall error RU", locale = "ru")
@Composable
private fun PaywallErrorPreview() {
    PreviewPaywall(
        initialState = PaywallProductsState.Error,
        selectedProduct = null,
        products = emptyList(),
        purchasesAvailable = true,
        platform = AppPlatform.Android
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
        platform = AppPlatform.Android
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
        platform = AppPlatform.Ios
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
        platform = AppPlatform.Android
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
        platform = AppPlatform.Android
    )
}

@Composable
private fun PreviewPaywall(
    initialState: PaywallProductsState,
    selectedProduct: PremiumProductId?,
    products: List<PremiumProduct>,
    purchasesAvailable: Boolean,
    platform: AppPlatform
) {
    val coroutineScope = rememberCoroutineScope()
    val state = remember(initialState, products, selectedProduct, purchasesAvailable) {
        PaywallScreenState(
            premiumStore = PreviewPremiumStore(
                products = products,
                purchasesAvailable = purchasesAvailable
            ),
            coroutineScope = coroutineScope,
            initialProductsState = initialState
        )
    }

    LaunchedEffect(state, selectedProduct) {
        selectedProduct?.let(state::selectProduct)
    }

    PreviewTheme {
        PaywallScreenPreview(state = state, platform = platform)
    }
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
        platform = AppPlatform.Android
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
        platform = AppPlatform.Android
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
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf(1, 2, 3, 4, 5, 11, 21, 22, 25).forEach { count ->
                Text(
                    text = pluralStringResource(
                        Res.plurals.paywall_trial_badge,
                        count,
                        count
                    )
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
                .padding(16.dp)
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
                technicalMessage = "The payment was declined by the issuer."
            ),
            versionName = "5.0.4",
            onDismiss = {}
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
            onDismiss = {}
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
                details = "Network timeout"
            ),
            onDismiss = {}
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
        platform = AppPlatform.Android
    )
}

