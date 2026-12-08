package epicarchitect.breakbadhabits.screens.premium

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import epicarchitect.breakbadhabits.premium.PremiumProduct
import epicarchitect.breakbadhabits.resources.Res
import epicarchitect.breakbadhabits.resources.paywall_continue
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
    selectedProduct: PremiumProduct?,
    showCta: Boolean,
) {
    val actionState = state.actionState
    val actionInProgress = actionState.isInProgress()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 16.dp),
    ) {
        if (state.purchasesAvailable) {
            val product = selectedProduct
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
                        PaywallCtaSkeleton()
                    } else if (showCta && product != null) {
                        PaywallContinueButton(
                            label = stringResource(Res.string.paywall_continue),
                            enabled = actionInProgress.not(),
                            purchasing = actionState is PaywallActionState.Purchasing,
                            onClick = state::purchase,
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun PaywallFooterShimmer() {
    val progress = rememberPaywallShimmerProgress()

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
            progress = progress,
        )
        PaywallFooterSeparator()
        PaywallFooterShimmerBlock(
            text = stringResource(Res.string.paywall_terms),
            progress = progress,
        )
        PaywallFooterSeparator()
        PaywallFooterShimmerBlock(
            text = stringResource(Res.string.paywall_privacy),
            progress = progress,
        )
    }
}

@Composable
private fun PaywallFooterShimmerBlock(
    text: String,
    progress: Float,
) {
    Box {
        Text(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
            text = text,
            color = Color.Transparent,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
        )
        SkeletonBlock(
            progress = progress,
            modifier = Modifier.matchParentSize(),
            shape = RoundedCornerShape(8.dp),
        )
    }
}

@Composable
internal fun PaywallLegalFooter(state: PaywallScreenState) {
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
            onClick = state::restorePurchases,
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
) {
    Text(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 4.dp),
        text = text,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.labelSmall,
        maxLines = 1,
    )
}

@Composable
private fun PaywallFooterSeparator() {
    Text(
        modifier = Modifier.padding(horizontal = 2.dp, vertical = 4.dp),
        text = "·",
        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f),
        style = MaterialTheme.typography.labelSmall,
    )
}

@Composable
private fun PaywallContinueButton(
    label: String,
    enabled: Boolean,
    purchasing: Boolean,
    onClick: () -> Unit,
) {
    PrimaryButton(
        modifier = Modifier.fillMaxWidth(),
        text = label,
        enabled = enabled,
        loading = purchasing,
        onClick = onClick,
    )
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
