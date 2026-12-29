package epicarchitect.breakbadhabits.screens.premium

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import epicarchitect.breakbadhabits.premium.ProductId
import epicarchitect.breakbadhabits.premium.StoreProduct
import epicarchitect.breakbadhabits.resources.Res
import epicarchitect.breakbadhabits.resources.paywall_autorenew_hint
import epicarchitect.breakbadhabits.resources.paywall_continue
import epicarchitect.breakbadhabits.resources.paywall_lifetime_note
import epicarchitect.breakbadhabits.resources.paywall_privacy
import epicarchitect.breakbadhabits.resources.paywall_restore
import epicarchitect.breakbadhabits.resources.paywall_terms
import epicarchitect.breakbadhabits.uikit.PreviewTheme
import epicarchitect.breakbadhabits.uikit.PrimaryButton
import epicarchitect.breakbadhabits.url.PrivacyPolicyUrl
import epicarchitect.breakbadhabits.url.TermsOfUseUrl
import epicarchitect.breakbadhabits.url.openUrl
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun PaywallCta(
    state: PaywallScreenState,
    selectedProduct: StoreProduct?,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 16.dp),
    ) {
        if (state.purchasesAvailable) {
            if (selectedProduct != null) {
                PaywallPlanNote(product = selectedProduct)
            }
            PaywallCtaButton(
                state = state,
                selectedProduct = selectedProduct,
            )
        }
    }
}

@Composable
private fun PaywallPlanNote(product: StoreProduct) {
    val noteHeight = with(LocalDensity.current) {
        (MaterialTheme.typography.bodySmall.lineHeight * 3).toPx().toDp()
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = noteHeight)
            .padding(bottom = 10.dp),
        contentAlignment = Alignment.BottomCenter,
    ) {
        val text = stringResource(
            if (product.id == ProductId.Lifetime) {
                Res.string.paywall_lifetime_note
            } else {
                Res.string.paywall_autorenew_hint
            },
        )
        AnimatedContent(
            modifier = Modifier.fillMaxWidth(),
            targetState = text,
            contentAlignment = Alignment.BottomCenter,
            label = "paywallPlanNote",
        ) { text ->
            Text(
                text = text,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun PaywallCtaButton(
    state: PaywallScreenState,
    selectedProduct: StoreProduct?,
) {
    val actionState = state.actionState

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp),
    ) {
        AnimatedContent(
            modifier = Modifier.fillMaxWidth(),
            targetState = state.productsState,
            transitionSpec = { paywallContentTransition() },
            contentAlignment = Alignment.Center,
            label = "paywallCta",
        ) { productsState ->
            if (productsState is PaywallProductsState.Loading) {
                SkeletonBlock(
                    progressProvider = rememberPaywallShimmerProgress(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = MaterialTheme.shapes.extraLarge,
                )
            } else if (selectedProduct != null) {
                PrimaryButton(
                    modifier = Modifier.fillMaxWidth(),
                    text = stringResource(Res.string.paywall_continue),
                    enabled = actionState.isInProgress().not(),
                    loading = actionState is PaywallActionState.Purchasing,
                    onClick = state::purchase,
                )
            }
        }
    }
}

@Composable
internal fun PaywallFooterShimmer() {
    val progressProvider = rememberPaywallShimmerProgress()

    FlowRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(
            space = 4.dp,
            alignment = Alignment.CenterHorizontally,
        ),
    ) {
        PaywallFooterShimmerBlock(
            text = stringResource(Res.string.paywall_restore),
            progressProvider = progressProvider,
        )
        PaywallFooterSeparator()
        PaywallFooterShimmerBlock(
            text = stringResource(Res.string.paywall_terms),
            progressProvider = progressProvider,
        )
        PaywallFooterSeparator()
        PaywallFooterShimmerBlock(
            text = stringResource(Res.string.paywall_privacy),
            progressProvider = progressProvider,
        )
    }
}

@Composable
private fun PaywallFooterShimmerBlock(
    text: String,
    progressProvider: () -> Float,
) {
    Box {
        Text(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
            text = text,
            color = Color.Transparent,
            style = MaterialTheme.typography.labelMedium,
            maxLines = 1,
        )
        SkeletonBlock(
            progressProvider = progressProvider,
            modifier = Modifier.matchParentSize(),
            shape = MaterialTheme.shapes.small,
        )
    }
}

@Composable
internal fun PaywallLegalFooter(
    restoreInProgress: Boolean,
    onRestore: () -> Unit,
) {
    FlowRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(
            space = 4.dp,
            alignment = Alignment.CenterHorizontally,
        ),
    ) {
        PaywallFooterLink(
            text = stringResource(Res.string.paywall_restore),
            onClick = onRestore,
            loading = restoreInProgress,
        )
        PaywallFooterSeparator()
        PaywallFooterLink(
            text = stringResource(Res.string.paywall_terms),
            onClick = { openUrl(TermsOfUseUrl) },
        )
        PaywallFooterSeparator()
        PaywallFooterLink(
            text = stringResource(Res.string.paywall_privacy),
            onClick = { openUrl(PrivacyPolicyUrl) },
        )
    }
}

@Composable
private fun PaywallFooterLink(
    text: String,
    onClick: () -> Unit,
    loading: Boolean = false,
) {
    Row(
        modifier = Modifier
            .clip(MaterialTheme.shapes.small)
            .clickable(enabled = !loading, onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(14.dp),
                color = MaterialTheme.colorScheme.primary,
                strokeWidth = 2.dp,
            )
        }
        Text(
            text = text,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.labelMedium,
            maxLines = 1,
        )
    }
}

@Composable
private fun PaywallFooterSeparator() {
    Text(
        modifier = Modifier.padding(horizontal = 2.dp, vertical = 4.dp),
        text = "·",
        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f),
        style = MaterialTheme.typography.labelMedium,
    )
}

@Preview(locale = "en")
@Preview(locale = "ru")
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

@Preview(locale = "en")
@Preview(locale = "ru")
@Composable
private fun PaywallLegalFooterPreview() {
    PreviewTheme {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            PaywallLegalFooter(
                restoreInProgress = false,
                onRestore = {},
            )
            PaywallLegalFooter(
                restoreInProgress = true,
                onRestore = {},
            )
        }
    }
}
