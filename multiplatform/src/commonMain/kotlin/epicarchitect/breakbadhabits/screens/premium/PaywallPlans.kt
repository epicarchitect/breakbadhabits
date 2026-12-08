@file:Suppress("MagicNumber")

package epicarchitect.breakbadhabits.screens.premium

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import epicarchitect.breakbadhabits.infrastructure.AppPlatform
import epicarchitect.breakbadhabits.premium.PremiumProduct
import epicarchitect.breakbadhabits.premium.PremiumProductId
import epicarchitect.breakbadhabits.premium.premiumYearSavings
import epicarchitect.breakbadhabits.resources.Res
import epicarchitect.breakbadhabits.resources.paywall_analytics_per_year
import epicarchitect.breakbadhabits.resources.paywall_googleplay_unavailable_message
import epicarchitect.breakbadhabits.resources.paywall_googleplay_unavailable_title
import epicarchitect.breakbadhabits.resources.paywall_ios_message
import epicarchitect.breakbadhabits.resources.paywall_ios_title
import epicarchitect.breakbadhabits.resources.paywall_per_month
import epicarchitect.breakbadhabits.resources.paywall_products_error
import epicarchitect.breakbadhabits.resources.paywall_products_error_reason
import epicarchitect.breakbadhabits.resources.paywall_retry
import epicarchitect.breakbadhabits.resources.paywall_tariff_lifetime_note
import epicarchitect.breakbadhabits.resources.paywall_tariff_month_note
import epicarchitect.breakbadhabits.resources.paywall_trial_badge
import epicarchitect.breakbadhabits.uikit.PreviewTheme
import epicarchitect.breakbadhabits.uikit.PrimaryButton
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun PaywallPlans(
    state: PaywallScreenState,
    platform: AppPlatform,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(top = 8.dp),
    ) {
        if (state.purchasesAvailable.not()) {
            if (platform == AppPlatform.Ios) {
                PaywallUnavailableNotice(
                    title = Res.string.paywall_ios_title,
                    message = Res.string.paywall_ios_message,
                )
            } else {
                Spacer(Modifier.height(12.dp))
                PaywallUnavailableNotice(
                    title = Res.string.paywall_googleplay_unavailable_title,
                    message = Res.string.paywall_googleplay_unavailable_message,
                )
            }
        } else if (LocalInspectionMode.current) {
            PaywallPlansContent(
                state = state,
                productsState = state.productsState,
            )
        } else {
            AnimatedContent(
                targetState = state.productsState,
                transitionSpec = { paywallContentTransition() },
                contentAlignment = Alignment.TopStart,
                label = "paywallPlans",
            ) { productsState ->
                PaywallPlansContent(
                    state = state,
                    productsState = productsState,
                )
            }
        }
    }
}

@Composable
private fun PaywallPlansContent(
    state: PaywallScreenState,
    productsState: PaywallProductsState,
) {
    when (productsState) {
        PaywallProductsState.Loading -> PaywallPlansSkeleton()

        PaywallProductsState.Error -> PaywallProductsError(state = state)

        is PaywallProductsState.Loaded -> PaywallTariffs(
            state = state,
            products = productsState.products.toImmutableList(),
        )
    }
}

@Composable
private fun PaywallTariffs(
    state: PaywallScreenState,
    products: ImmutableList<PremiumProduct>,
) {
    val monthly = products.find { it.id == PremiumProductId.Month }
    val year = products.find { it.id == PremiumProductId.Year }
    val lifetime = products.find { it.id == PremiumProductId.Lifetime }
    val savings = premiumYearSavings(monthly = monthly, year = year)
    val discount = savings?.discountPercent
    val savingsAmount = year?.savingsAmountLabel
    val yearNote = year?.monthlyPriceLabel?.let { monthlyLabel ->
        stringResource(Res.string.paywall_per_month, monthlyLabel)
    } ?: stringResource(Res.string.paywall_analytics_per_year)
    val monthNote = monthly?.trialDays?.let { trialDays ->
        pluralStringResource(Res.plurals.paywall_trial_badge, trialDays, trialDays)
    } ?: stringResource(Res.string.paywall_tariff_month_note)

    val tariffs = listOf(
        PaywallTariffOption(
            id = PremiumProductId.Month,
            product = monthly,
            note = monthNote,
            discountPercent = null,
            savingsAmount = null,
        ),
        PaywallTariffOption(
            id = PremiumProductId.Year,
            product = year,
            note = yearNote,
            discountPercent = discount,
            savingsAmount = savingsAmount,
        ),
        PaywallTariffOption(
            id = PremiumProductId.Lifetime,
            product = lifetime,
            note = stringResource(Res.string.paywall_tariff_lifetime_note),
            discountPercent = null,
            savingsAmount = null,
        ),
    )

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        tariffs.forEach { tariff ->
            PaywallTariffRow(
                tariff = tariff,
                selected = state.selectedProductId == tariff.id,
                onSelect = { state.selectProduct(tariff.id) },
            )
        }
    }
}

@Composable
private fun PaywallPlansSkeleton() {
    val progress = rememberPaywallShimmerProgress()
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        repeat(3) { index ->
            PaywallTariffSkeleton(
                progress = progress,
                withSavings = index == 1,
            )
        }
    }
}

@Composable
private fun PaywallTariffSkeleton(
    progress: Float,
    withSavings: Boolean,
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(80.dp),
        shape = MaterialTheme.shapes.medium,
        color = Color.Transparent,
        border = BorderStroke(
            width = 1.dp,
            color = scheme.outlineVariant.copy(alpha = 0.35f),
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SkeletonBlock(
                progress = progress,
                modifier = Modifier.size(20.dp),
                shape = CircleShape,
            )
            SkeletonTitleColumn(
                progress = progress,
                withSavings = withSavings,
                modifier = Modifier.weight(1f),
            )
            SkeletonPriceColumn(
                progress = progress,
                withSavings = withSavings,
            )
        }
    }
}

@Composable
private fun SkeletonTitleColumn(
    progress: Float,
    withSavings: Boolean,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SkeletonBlock(
                progress = progress,
                modifier = Modifier
                    .width(72.dp)
                    .height(14.dp),
                shape = RoundedCornerShape(6.dp),
            )
            if (withSavings) {
                SkeletonBlock(
                    progress = progress,
                    modifier = Modifier
                        .width(38.dp)
                        .height(18.dp),
                    shape = RoundedCornerShape(50),
                )
            }
        }
        SkeletonBlock(
            progress = progress,
            modifier = Modifier
                .width(92.dp)
                .height(9.dp),
            shape = RoundedCornerShape(6.dp),
        )
    }
}

@Composable
private fun SkeletonPriceColumn(
    progress: Float,
    withSavings: Boolean,
) {
    Column(
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        SkeletonBlock(
            progress = progress,
            modifier = Modifier
                .width(78.dp)
                .height(20.dp),
            shape = RoundedCornerShape(6.dp),
        )
        SkeletonBlock(
            progress = progress,
            modifier = Modifier
                .width(if (withSavings) 78.dp else 40.dp)
                .height(9.dp),
            shape = RoundedCornerShape(6.dp),
        )
    }
}

@Composable
private fun PaywallProductsError(state: PaywallScreenState) {
    val scheme = MaterialTheme.colorScheme

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
        shape = MaterialTheme.shapes.large,
        color = scheme.onSurface.copy(alpha = 0.035f),
        border = BorderStroke(width = 1.dp, color = scheme.outlineVariant.copy(alpha = 0.60f)),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .background(
                        color = scheme.primary.copy(alpha = 0.12f),
                        shape = CircleShape,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    modifier = Modifier.size(26.dp),
                    imageVector = Icons.Filled.ErrorOutline,
                    contentDescription = null,
                    tint = scheme.primary,
                )
            }
            Spacer(Modifier.height(14.dp))
            Text(
                text = stringResource(Res.string.paywall_products_error),
                color = scheme.onBackground,
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = stringResource(Res.string.paywall_products_error_reason),
                color = scheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(18.dp))
            PrimaryButton(
                modifier = Modifier.fillMaxWidth(),
                text = stringResource(Res.string.paywall_retry),
                onClick = state::loadProducts,
            )
        }
    }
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
