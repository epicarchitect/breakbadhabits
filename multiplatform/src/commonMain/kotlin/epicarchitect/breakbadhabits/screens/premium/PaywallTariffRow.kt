package epicarchitect.breakbadhabits.screens.premium

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import epicarchitect.breakbadhabits.format.formatted
import epicarchitect.breakbadhabits.premium.PremiumYearSavings
import epicarchitect.breakbadhabits.premium.ProductId
import epicarchitect.breakbadhabits.premium.Promotion
import epicarchitect.breakbadhabits.premium.StoreProduct
import epicarchitect.breakbadhabits.resources.Res
import epicarchitect.breakbadhabits.resources.paywall_discount
import epicarchitect.breakbadhabits.resources.paywall_plan_savings
import epicarchitect.breakbadhabits.resources.paywall_promotion_until
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Clock

@Composable
internal fun PaywallTariffRow(
    product: StoreProduct,
    savings: PremiumYearSavings?,
    selected: Boolean,
    onSelect: () -> Unit,
) {
    val id = product.id
    val scheme = MaterialTheme.colorScheme
    val shape = MaterialTheme.shapes.medium
    val softAccent = lerp(start = scheme.primary, stop = scheme.onPrimary, fraction = 0.45f)
    val promotion = product.activePromotion(now = Clock.System.now())
    val unit = product.unitLabel()
    val savingsAmount = if (promotion == null) (product as? StoreProduct.Subscription)?.savingsAmountLabel else null
    val discountPercent = if (id == ProductId.Year) savings?.discountPercent else null

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 80.dp),
        onClick = onSelect,
        shape = shape,
        color = Color.Transparent,
        border = BorderStroke(
            width = 1.dp,
            color = paywallTariffBorderColor(selected = selected, scheme = scheme),
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    brush = paywallTariffBrush(selected = selected, scheme = scheme),
                    shape = shape,
                )
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            PaywallTariffIndicator(selected = selected)
            PaywallTariffTitleColumn(
                title = stringResource(id.titleResource()),
                note = product.tariffNote(introNote = product.introNote(unit = unit.orEmpty())),
                highlighted = id == ProductId.Year,
                badgeDiscountPercent = promotion?.percent ?: discountPercent,
                softAccent = softAccent,
            )
            PaywallTariffPriceColumn(
                product = product,
                promotion = promotion,
                unit = unit,
                savingsAmount = savingsAmount,
                softAccent = softAccent,
            )
        }
    }
}

@Composable
private fun PaywallTariffIndicator(selected: Boolean) {
    val scheme = MaterialTheme.colorScheme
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
                shape = CircleShape,
            )
            .padding(4.dp),
    ) {
        if (selected) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(color = scheme.primary, shape = CircleShape),
            )
        }
    }
}

@Composable
private fun RowScope.PaywallTariffTitleColumn(
    title: String,
    note: String?,
    highlighted: Boolean,
    badgeDiscountPercent: Int?,
    softAccent: Color,
) {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                modifier = Modifier.weight(weight = 1f, fill = false),
                text = title,
                color = scheme.onBackground,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            badgeDiscountPercent?.let { discountPercent ->
                PaywallTariffDiscountBadge(
                    discountPercent = discountPercent,
                    softAccent = softAccent,
                )
            }
        }
        note?.let { noteText ->
            Text(
                text = noteText,
                color = if (highlighted) {
                    scheme.onBackground
                } else {
                    scheme.onSurfaceVariant
                },
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

@Composable
private fun PaywallTariffDiscountBadge(
    discountPercent: Int,
    softAccent: Color,
) {
    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(50)
    Box(
        modifier = Modifier
            .clip(shape)
            .background(scheme.primary.copy(alpha = 0.17f))
            .border(
                width = 1.dp,
                color = scheme.primary.copy(alpha = 0.38f),
                shape = shape,
            )
            .padding(horizontal = 8.dp, vertical = 4.dp),
    ) {
        Text(
            text = stringResource(Res.string.paywall_discount, discountPercent),
            color = softAccent,
            style = MaterialTheme.typography.labelSmall.copy(
                letterSpacing = 0.sp,
            ),
        )
    }
}

@Composable
private fun PaywallTariffPriceColumn(
    product: StoreProduct,
    promotion: Promotion?,
    unit: String?,
    savingsAmount: String?,
    softAccent: Color,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        PaywallTariffPriceRow(
            priceLabel = product.priceLabel,
            basePriceLabel = promotion?.basePriceLabel,
            unit = unit,
        )
        savingsAmount?.let { savingsLabel ->
            Text(
                text = stringResource(Res.string.paywall_plan_savings, savingsLabel),
                color = softAccent,
                style = MaterialTheme.typography.labelMedium.copy(
                    lineHeight = 14.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 0.sp,
                ),
            )
        }
        promotion?.promotionEndDate()?.formatted()?.let { promotionUntil ->
            Text(
                text = stringResource(Res.string.paywall_promotion_until, promotionUntil),
                color = scheme.onSurface.copy(alpha = 0.45f),
                style = MaterialTheme.typography.labelSmall.copy(
                    lineHeight = 13.sp,
                    fontWeight = FontWeight.Normal,
                    letterSpacing = 0.sp,
                ),
            )
        }
    }
}

@Composable
private fun PaywallTariffPriceRow(
    priceLabel: String,
    basePriceLabel: String?,
    unit: String?,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        basePriceLabel?.let { label ->
            Text(
                modifier = Modifier.alignByBaseline(),
                text = label,
                color = scheme.onSurface.copy(alpha = 0.45f),
                style = MaterialTheme.typography.labelMedium.copy(
                    lineHeight = 14.sp,
                    fontWeight = FontWeight.Normal,
                    letterSpacing = 0.sp,
                ),
                textDecoration = TextDecoration.LineThrough,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(
            modifier = Modifier.alignByBaseline(),
            text = priceLabel,
            color = scheme.onBackground,
            style = MaterialTheme.typography.titleLarge.copy(
                lineHeight = 24.sp,
                letterSpacing = (-0.4).sp,
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        unit?.let { unitText ->
            Text(
                modifier = Modifier.alignByBaseline(),
                text = unitText,
                color = scheme.onSurface.copy(alpha = 0.60f),
                style = MaterialTheme.typography.labelMedium.copy(
                    lineHeight = 14.sp,
                    fontWeight = FontWeight.Normal,
                    letterSpacing = 0.sp,
                ),
                maxLines = 1,
            )
        }
    }
}

private fun paywallTariffBrush(
    selected: Boolean,
    scheme: ColorScheme,
) = Brush.linearGradient(
    colors = if (selected) {
        listOf(
            scheme.primary.copy(alpha = 0.24f),
            scheme.primary.copy(alpha = 0.08f),
        )
    } else {
        listOf(
            scheme.onSurface.copy(alpha = 0.045f),
            scheme.onSurface.copy(alpha = 0.018f),
        )
    },
)

private fun paywallTariffBorderColor(
    selected: Boolean,
    scheme: ColorScheme,
) = if (selected) {
    scheme.primary.copy(alpha = 0.72f)
} else {
    scheme.outlineVariant.copy(alpha = 0.50f)
}
