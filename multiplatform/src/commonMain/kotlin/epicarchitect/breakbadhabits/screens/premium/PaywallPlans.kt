package epicarchitect.breakbadhabits.screens.premium

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import epicarchitect.breakbadhabits.format.formatted
import epicarchitect.breakbadhabits.infrastructure.AppTimeZone
import epicarchitect.breakbadhabits.infrastructure.AppPlatform
import epicarchitect.breakbadhabits.premium.PremiumProduct
import epicarchitect.breakbadhabits.premium.PremiumProductId
import epicarchitect.breakbadhabits.premium.premiumYearSavings
import epicarchitect.breakbadhabits.resources.Res
import epicarchitect.breakbadhabits.resources.paywall_analytics_per_year
import epicarchitect.breakbadhabits.resources.paywall_discount
import epicarchitect.breakbadhabits.resources.paywall_googleplay_unavailable_message
import epicarchitect.breakbadhabits.resources.paywall_googleplay_unavailable_title
import epicarchitect.breakbadhabits.resources.paywall_intro_offer
import epicarchitect.breakbadhabits.resources.paywall_ios_message
import epicarchitect.breakbadhabits.resources.paywall_ios_title
import epicarchitect.breakbadhabits.resources.paywall_offer_lifetime
import epicarchitect.breakbadhabits.resources.paywall_offer_month
import epicarchitect.breakbadhabits.resources.paywall_offer_year
import epicarchitect.breakbadhabits.resources.paywall_per_month
import epicarchitect.breakbadhabits.resources.paywall_plan_savings
import epicarchitect.breakbadhabits.resources.paywall_plan_unit_month
import epicarchitect.breakbadhabits.resources.paywall_plan_unit_year
import epicarchitect.breakbadhabits.resources.paywall_products_error
import epicarchitect.breakbadhabits.resources.paywall_products_error_reason
import epicarchitect.breakbadhabits.resources.paywall_promotion_until
import epicarchitect.breakbadhabits.resources.paywall_retry
import epicarchitect.breakbadhabits.resources.paywall_support_email
import epicarchitect.breakbadhabits.resources.paywall_tariff_lifetime_note
import epicarchitect.breakbadhabits.resources.paywall_tariff_month_note
import epicarchitect.breakbadhabits.resources.paywall_trial_badge
import epicarchitect.breakbadhabits.uikit.PrimaryButton
import epicarchitect.breakbadhabits.url.SUPPORT_EMAIL
import epicarchitect.breakbadhabits.url.openUrl
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Clock

@Composable
internal fun PaywallPlans(
    state: PaywallScreenState,
    platform: AppPlatform,
    modifier: Modifier
) {
    Column(
        modifier = modifier.padding(top = 8.dp)
    ) {
        if (state.purchasesAvailable.not()) {
            if (platform == AppPlatform.Ios) {
                PaywallUnavailableNotice(
                    title = Res.string.paywall_ios_title,
                    message = Res.string.paywall_ios_message
                )
            } else {
                Spacer(Modifier.height(12.dp))
                PaywallUnavailableNotice(
                    title = Res.string.paywall_googleplay_unavailable_title,
                    message = Res.string.paywall_googleplay_unavailable_message
                )
            }
        } else if (LocalInspectionMode.current) {
            PaywallPlansContent(
                state = state,
                productsState = state.productsState
            )
        } else {
            AnimatedContent(
                targetState = state.productsState,
                transitionSpec = { paywallContentTransition() },
                contentAlignment = Alignment.TopStart,
                label = "paywallPlans"
            ) { productsState ->
                PaywallPlansContent(
                    state = state,
                    productsState = productsState
                )
            }
        }
    }
}

@Composable
private fun PaywallPlansContent(
    state: PaywallScreenState,
    productsState: PaywallProductsState
) {
    when (productsState) {
        PaywallProductsState.Loading -> PaywallPlansSkeleton()
        PaywallProductsState.Error -> PaywallProductsError(state = state)
        is PaywallProductsState.Loaded -> PaywallTariffs(
            state = state,
            products = productsState.products
        )
    }
}

@Composable
private fun PaywallTariffs(
    state: PaywallScreenState,
    products: List<PremiumProduct>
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
            savingsAmount = null
        ),
        PaywallTariffOption(
            id = PremiumProductId.Year,
            product = year,
            note = yearNote,
            discountPercent = discount,
            savingsAmount = savingsAmount
        ),
        PaywallTariffOption(
            id = PremiumProductId.Lifetime,
            product = lifetime,
            note = stringResource(Res.string.paywall_tariff_lifetime_note),
            discountPercent = null,
            savingsAmount = null
        )
    )

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        tariffs.forEach { tariff ->
            PaywallTariffRow(
                tariff = tariff,
                selected = state.selectedProductId == tariff.id,
                onSelect = { state.selectProduct(tariff.id) }
            )
        }
    }
}

private data class PaywallTariffOption(
    val id: PremiumProductId,
    val product: PremiumProduct?,
    val note: String?,
    val discountPercent: Int?,
    val savingsAmount: String?
)

@Composable
private fun PaywallTariffRow(
    tariff: PaywallTariffOption,
    selected: Boolean,
    onSelect: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val shape = MaterialTheme.shapes.medium
    val softAccent = lerp(scheme.primary, scheme.onPrimary, 0.45f)
    val fillBrush = if (selected) {
        Brush.linearGradient(
            colors = listOf(
                scheme.primary.copy(alpha = 0.24f),
                scheme.primary.copy(alpha = 0.08f)
            )
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                scheme.onSurface.copy(alpha = 0.045f),
                scheme.onSurface.copy(alpha = 0.018f)
            )
        )
    }
    val unit = when (tariff.id) {
        PremiumProductId.Month -> stringResource(Res.string.paywall_plan_unit_month)
        PremiumProductId.Year -> stringResource(Res.string.paywall_plan_unit_year)
        PremiumProductId.Lifetime -> null
    }
    val now = Clock.System.now()
    val promotion = tariff.product
        ?.promotion
        ?.takeIf { it.endDate == null || it.endDate > now }
    val badgeDiscountPercent = promotion?.percent ?: tariff.discountPercent
    val introNote = tariff.product?.introOffer?.let { (priceLabel, nextPriceLabel) ->
        stringResource(Res.string.paywall_intro_offer, priceLabel, nextPriceLabel, unit.orEmpty())
    }
    val note = if (tariff.product?.trialDays == null && introNote != null) {
        introNote
    } else {
        tariff.note
    }
    val promotionUntil = promotion?.endDate?.let { endDate ->
        endDate
            .toLocalDateTime(AppTimeZone)
            .date
            .formatted()
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 80.dp),
        onClick = onSelect,
        enabled = tariff.product != null,
        shape = shape,
        color = Color.Transparent,
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) {
                scheme.primary.copy(alpha = 0.72f)
            } else {
                scheme.outlineVariant.copy(alpha = 0.50f)
            }
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(fillBrush, shape)
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .border(
                        width = 1.5.dp,
                        color = if (selected) {
                            scheme.primary
                        } else {
                            scheme.onSurface.copy(alpha = 0.28f)
                        },
                        shape = CircleShape
                    )
                    .padding(4.dp)
            ) {
                if (selected) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(scheme.primary, CircleShape)
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        modifier = Modifier.weight(1f, fill = false),
                        text = stringResource(tariff.id.titleResource()),
                        color = scheme.onBackground,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    badgeDiscountPercent?.let { discountPercent ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(scheme.primary.copy(alpha = 0.17f))
                                .border(
                                    width = 1.dp,
                                    color = scheme.primary.copy(alpha = 0.38f),
                                    shape = RoundedCornerShape(50)
                                )
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = stringResource(
                                    Res.string.paywall_discount,
                                    discountPercent
                                ),
                                color = softAccent,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    letterSpacing = 0.sp
                                )
                            )
                        }
                    }
                }
                note?.let { noteText ->
                    Text(
                        text = noteText,
                        color = if (tariff.id == PremiumProductId.Year) {
                            scheme.onBackground
                        } else {
                            scheme.onSurfaceVariant
                        },
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    promotion?.let { promotion ->
                        Text(
                            modifier = Modifier.alignByBaseline(),
                            text = promotion.basePriceLabel,
                            color = scheme.onSurface.copy(alpha = 0.45f),
                            style = MaterialTheme.typography.labelMedium.copy(
                                lineHeight = 14.sp,
                                fontWeight = FontWeight.Normal,
                                letterSpacing = 0.sp
                            ),
                            textDecoration = TextDecoration.LineThrough,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        modifier = Modifier.alignByBaseline(),
                        text = tariff.product?.priceLabel ?: "—",
                        color = scheme.onBackground,
                        style = MaterialTheme.typography.titleLarge.copy(
                            lineHeight = 24.sp,
                            letterSpacing = (-0.4).sp
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    unit?.let { unitText ->
                        Text(
                            modifier = Modifier.alignByBaseline(),
                            text = unitText,
                            color = scheme.onSurface.copy(alpha = 0.60f),
                            style = MaterialTheme.typography.labelMedium.copy(
                                lineHeight = 14.sp,
                                fontWeight = FontWeight.Normal,
                                letterSpacing = 0.sp
                            ),
                            maxLines = 1
                        )
                    }
                }
                if (promotion == null) {
                    tariff.savingsAmount?.let { amount ->
                        Text(
                            text = stringResource(Res.string.paywall_plan_savings, amount),
                            color = softAccent,
                            style = MaterialTheme.typography.labelMedium.copy(
                                lineHeight = 14.sp,
                                fontWeight = FontWeight.Medium,
                                letterSpacing = 0.sp
                            )
                        )
                    }
                }
                promotionUntil?.let { until ->
                    Text(
                        text = stringResource(Res.string.paywall_promotion_until, until),
                        color = scheme.onSurface.copy(alpha = 0.45f),
                        style = MaterialTheme.typography.labelSmall.copy(
                            lineHeight = 13.sp,
                            fontWeight = FontWeight.Normal,
                            letterSpacing = 0.sp
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun PaywallPlansSkeleton() {
    val progress = rememberPaywallShimmerProgress()
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        repeat(3) { index ->
            PaywallTariffSkeleton(
                progress = progress,
                withSavings = index == 1
            )
        }
    }
}

@Composable
private fun PaywallTariffSkeleton(
    progress: Float,
    withSavings: Boolean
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
            color = scheme.outlineVariant.copy(alpha = 0.35f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SkeletonBlock(
                progress = progress,
                modifier = Modifier.size(20.dp),
                shape = CircleShape
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SkeletonBlock(
                        progress = progress,
                        modifier = Modifier
                            .width(72.dp)
                            .height(14.dp),
                        shape = RoundedCornerShape(6.dp)
                    )
                    if (withSavings) {
                        SkeletonBlock(
                            progress = progress,
                            modifier = Modifier
                                .width(38.dp)
                                .height(18.dp),
                            shape = RoundedCornerShape(50)
                        )
                    }
                }
                SkeletonBlock(
                    progress = progress,
                    modifier = Modifier
                        .width(92.dp)
                        .height(9.dp),
                    shape = RoundedCornerShape(6.dp)
                )
            }
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                SkeletonBlock(
                    progress = progress,
                    modifier = Modifier
                        .width(78.dp)
                        .height(20.dp),
                    shape = RoundedCornerShape(6.dp)
                )
                SkeletonBlock(
                    progress = progress,
                    modifier = Modifier
                        .width(if (withSavings) 78.dp else 40.dp)
                        .height(9.dp),
                    shape = RoundedCornerShape(6.dp)
                )
            }
        }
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
        border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = 0.60f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .background(
                        color = scheme.primary.copy(alpha = 0.12f),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    modifier = Modifier.size(26.dp),
                    imageVector = Icons.Filled.ErrorOutline,
                    contentDescription = null,
                    tint = scheme.primary
                )
            }
            Spacer(Modifier.height(14.dp))
            Text(
                text = stringResource(Res.string.paywall_products_error),
                color = scheme.onBackground,
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = stringResource(Res.string.paywall_products_error_reason),
                color = scheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(18.dp))
            PrimaryButton(
                modifier = Modifier.fillMaxWidth(),
                text = stringResource(Res.string.paywall_retry),
                onClick = state::loadProducts
            )
        }
    }
}

@Composable
private fun PaywallUnavailableNotice(
    title: StringResource,
    message: StringResource
) {
    val scheme = MaterialTheme.colorScheme
    val shape = MaterialTheme.shapes.large

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                brush = Brush.linearGradient(
                    colors = listOf(
                        scheme.primary.copy(alpha = 0.16f),
                        scheme.onSurface.copy(alpha = 0.035f)
                    )
                ),
                shape = shape
            )
            .border(
                border = BorderStroke(1.dp, scheme.primary.copy(alpha = 0.30f)),
                shape = shape
            )
            .padding(horizontal = 16.dp, vertical = 18.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(scheme.primary.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    modifier = Modifier.size(27.dp),
                    imageVector = Icons.Filled.Info,
                    contentDescription = null,
                    tint = scheme.primary
                )
            }
            Spacer(Modifier.height(12.dp))
            Text(
                text = stringResource(title),
                color = scheme.onBackground,
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = stringResource(message),
                color = scheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(12.dp))
            Text(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { openUrl("mailto:$SUPPORT_EMAIL") }
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                text = stringResource(Res.string.paywall_support_email, SUPPORT_EMAIL),
                color = scheme.primary,
                style = MaterialTheme.typography.labelLarge,
                textAlign = TextAlign.Center,
                textDecoration = TextDecoration.Underline
            )
        }
    }
}


private fun PremiumProductId.titleResource(): StringResource = when (this) {
    PremiumProductId.Lifetime -> Res.string.paywall_offer_lifetime
    PremiumProductId.Month -> Res.string.paywall_offer_month
    PremiumProductId.Year -> Res.string.paywall_offer_year
}
