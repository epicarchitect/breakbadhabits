package epicarchitect.breakbadhabits.screens.premium

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import epicarchitect.breakbadhabits.infrastructure.TargetStore
import epicarchitect.breakbadhabits.resources.Res
import epicarchitect.breakbadhabits.resources.app_name
import epicarchitect.breakbadhabits.resources.paywall_app_icon
import epicarchitect.breakbadhabits.uikit.AdaptiveContent
import epicarchitect.breakbadhabits.uikit.AdaptiveContentWidth
import epicarchitect.breakbadhabits.uikit.PremiumShimmerLabel
import epicarchitect.breakbadhabits.uikit.appGlow
import epicarchitect.breakbadhabits.uikit.screenBottomPadding
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun PaywallScreenBody(
    state: PaywallScreenState,
    targetStore: TargetStore,
    contentAlphaProvider: () -> Float,
    onFeatureClick: (PaywallFeature) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val screenBottom = screenBottomPadding(
        bottomPadding = 20.dp,
        horizontalPadding = 16.dp,
        contentWidth = AdaptiveContentWidth.Reading.maxWidth,
    )
    val selectedProduct = (state.productsState as? PaywallProductsState.Loaded)
        ?.products
        ?.find { it.id == state.selectedProductId }

    AdaptiveContent(
        modifier = modifier
            .fillMaxSize()
            .appGlow(
                background = MaterialTheme.colorScheme.background,
                glow = MaterialTheme.colorScheme.primary,
            )
            .statusBarsPadding(),
        width = AdaptiveContentWidth.Reading,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = contentAlphaProvider() },
        ) {
            PaywallBrandHeader(
                onClose = onClose,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
            ) {
                PaywallFeatureList(
                    onFeatureClick = onFeatureClick,
                    modifier = Modifier.fillMaxWidth(),
                )
                PaywallPlans(
                    state = state,
                    targetStore = targetStore,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                )
            }
            PaywallCta(
                state = state,
                selectedProduct = selectedProduct,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
            if (state.purchasesAvailable) {
                PaywallFooterSection(
                    state = state,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }
            Spacer(Modifier.height(20.dp + screenBottom))
        }
    }
}

@Composable
private fun PaywallFooterSection(
    state: PaywallScreenState,
    modifier: Modifier = Modifier,
) {
    AnimatedContent(
        modifier = modifier.fillMaxWidth(),
        targetState = state.productsState,
        transitionSpec = { paywallContentTransition() },
        contentAlignment = Alignment.TopCenter,
        label = "paywallFooter",
    ) { productsState ->
        when (productsState) {
            PaywallProductsState.Loading -> PaywallFooterShimmer()

            is PaywallProductsState.Loaded -> PaywallLegalFooter(
                restoreInProgress = state.restoreInProgress,
                onRestore = state::restorePurchases,
            )

            PaywallProductsState.Error -> Box(Modifier)
        }
    }
}

@Composable
private fun PaywallCloseButton(
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    Box(
        modifier = modifier
            .size(40.dp)
            .clip(CircleShape)
            .clickable(onClick = onClose),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            modifier = Modifier.size(24.dp),
            imageVector = Icons.Filled.Close,
            contentDescription = null,
            tint = scheme.onBackground,
        )
    }
}

@Composable
private fun PaywallBrandHeader(
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val iconShape = MaterialTheme.shapes.medium
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Image(
            modifier = Modifier
                .size(44.dp)
                .clip(iconShape)
                .background(scheme.background)
                .border(
                    width = 1.dp,
                    color = scheme.onSurface.copy(alpha = 0.09f),
                    shape = iconShape,
                ),
            painter = painterResource(Res.drawable.paywall_app_icon),
            contentDescription = null,
            contentScale = ContentScale.Crop,
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = stringResource(Res.string.app_name),
                color = scheme.onBackground,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            PremiumShimmerLabel()
        }
        PaywallCloseButton(onClose = onClose)
    }
}
