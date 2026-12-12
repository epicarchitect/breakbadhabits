@file:Suppress("MagicNumber")

package epicarchitect.breakbadhabits.screens.premium

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import epicarchitect.breakbadhabits.resources.Res
import epicarchitect.breakbadhabits.resources.paywall_feature_histogram_subtitle
import epicarchitect.breakbadhabits.resources.paywall_feature_histogram_title
import epicarchitect.breakbadhabits.resources.paywall_feature_risk_subtitle
import epicarchitect.breakbadhabits.resources.paywall_feature_risk_title
import epicarchitect.breakbadhabits.resources.paywall_feature_unlimited_subtitle
import epicarchitect.breakbadhabits.resources.paywall_feature_unlimited_title
import epicarchitect.breakbadhabits.resources.paywall_feature_widget_subtitle
import epicarchitect.breakbadhabits.resources.paywall_feature_widget_title
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

private val HeatLevels = listOf(
    0, 1, 0, 2, 0, 0, 1,
    1, 0, 2, 3, 1, 0, 0,
    1, 2, 0, 3, 4, 2, 0,
    1, 0, 2, 1, 0, 1, 0,
)

private val BarHeights = listOf(0.20f, 0.38f, 0.27f, 0.56f, 0.92f, 0.48f, 0.35f)
private val PaywallFeatureRowMinHeight = 74.dp

@Composable
internal fun PaywallFeatureList(modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val features = listOf(
        PaywallFeatureItem(
            title = Res.string.paywall_feature_unlimited_title,
            subtitle = Res.string.paywall_feature_unlimited_subtitle,
            visual = { UnlimitedArt() },
        ),
        PaywallFeatureItem(
            title = Res.string.paywall_feature_risk_title,
            subtitle = Res.string.paywall_feature_risk_subtitle,
            visual = { RiskHeatmap() },
        ),
        PaywallFeatureItem(
            title = Res.string.paywall_feature_histogram_title,
            subtitle = Res.string.paywall_feature_histogram_subtitle,
            visual = { AbstinenceBars() },
        ),
        PaywallFeatureItem(
            title = Res.string.paywall_feature_widget_title,
            subtitle = Res.string.paywall_feature_widget_subtitle,
            visual = { WidgetMini() },
        ),
    )

    Column(
        modifier = modifier.fillMaxWidth(),
    ) {
        features.forEachIndexed { index, feature ->
            PaywallFeatureRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = PaywallFeatureRowMinHeight),
                title = stringResource(feature.title),
                subtitle = stringResource(feature.subtitle),
                visual = feature.visual,
            )
            if (index != features.lastIndex) {
                HorizontalDivider(
                    color = scheme.outlineVariant.copy(alpha = 0.50f),
                    thickness = 1.dp,
                )
            }
        }
    }
}

private data class PaywallFeatureItem(
    val title: StringResource,
    val subtitle: StringResource,
    val visual: @Composable () -> Unit,
)

@Composable
private fun PaywallFeatureRow(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    visual: @Composable () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = scheme.onBackground,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = subtitle,
                color = scheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(14.dp))
        Box(
            modifier = Modifier
                .width(72.dp)
                .height(44.dp),
            contentAlignment = Alignment.Center,
        ) {
            visual()
        }
    }
}

@Composable
private fun UnlimitedArt() {
    val scheme = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .width(72.dp)
            .height(40.dp)
            .drawWithCache {
                val scale = minOf(a = size.width / 80f, b = size.height / 48f)
                val offsetX = (size.width - 80f * scale) / 2f
                val offsetY = (size.height - 48f * scale) / 2f

                fun x(value: Float) = value * scale + offsetX
                fun y(value: Float) = value * scale + offsetY

                val leftBody = unlimitedBodyPath(scale = scale, offsetX = offsetX, offsetY = offsetY, left = true)
                val rightBody = unlimitedBodyPath(scale = scale, offsetX = offsetX, offsetY = offsetY, left = false)
                val darkenTarget = if (scheme.background.luminance() < 0.5f) {
                    scheme.background
                } else {
                    scheme.onBackground
                }
                val lightBody = lerp(start = scheme.primary, stop = darkenTarget, fraction = 0.12f)
                val darkBody = lerp(start = scheme.primary, stop = darkenTarget, fraction = 0.38f)
                val leftGemBase = Offset(x = x(16f), y = y(40f))
                val rightGemBase = Offset(x = x(40f), y = y(40f))
                val gemSize = Size(width = 24f * scale, height = 5f * scale)
                val gemLeft = unlimitedGemPath(scale = scale, offsetX = offsetX, offsetY = offsetY, left = true)
                val gemRight = unlimitedGemPath(scale = scale, offsetX = offsetX, offsetY = offsetY, left = false)
                val lightGem = lerp(start = scheme.primary, stop = scheme.onPrimary, fraction = 0.42f)
                val darkGem = lerp(start = scheme.primary, stop = scheme.onPrimary, fraction = 0.16f)

                onDrawBehind {
                    drawPath(path = leftBody, color = lightBody)
                    drawPath(path = rightBody, color = darkBody)
                    drawUnlimitedTips(
                        scale = scale,
                        offsetX = offsetX,
                        offsetY = offsetY,
                        lightBody = lightBody,
                        darkBody = darkBody,
                    )
                    drawRect(color = lightBody.copy(alpha = 0.84f), topLeft = leftGemBase, size = gemSize)
                    drawRect(color = darkBody.copy(alpha = 0.84f), topLeft = rightGemBase, size = gemSize)
                    drawPath(path = gemLeft, color = lightGem)
                    drawPath(path = gemRight, color = darkGem)
                }
            },
    )
}

private fun DrawScope.drawUnlimitedTips(
    scale: Float,
    offsetX: Float,
    offsetY: Float,
    lightBody: Color,
    darkBody: Color,
) {
    fun x(value: Float) = value * scale + offsetX
    fun y(value: Float) = value * scale + offsetY
    val tipCenter = lerp(start = lightBody, stop = darkBody, fraction = 0.5f)
    listOf(
        Triple(first = 6f, second = 13f, third = lightBody),
        Triple(first = 25f, second = 10f, third = lightBody),
        Triple(first = 40f, second = 4f, third = tipCenter),
        Triple(first = 55f, second = 10f, third = darkBody),
        Triple(first = 74f, second = 13f, third = darkBody),
    ).forEach { (tipX, tipY, tipColor) ->
        drawCircle(
            color = tipColor,
            radius = if (tipX == 40f) 2f * scale else 1.8f * scale,
            center = Offset(x = x(tipX), y = y(tipY)),
        )
    }
}

private fun unlimitedBodyPath(
    scale: Float,
    offsetX: Float,
    offsetY: Float,
    left: Boolean,
): Path {
    fun x(value: Float) = value * scale + offsetX
    fun y(value: Float) = value * scale + offsetY
    return Path().apply {
        moveTo(x = x(40f), y = y(37f))
        if (left) {
            lineTo(x = x(16f), y = y(37f))
            lineTo(x = x(6f), y = y(13f))
            lineTo(x = x(18f), y = y(23f))
            lineTo(x = x(25f), y = y(10f))
            lineTo(x = x(31f), y = y(23f))
        } else {
            lineTo(x = x(64f), y = y(37f))
            lineTo(x = x(74f), y = y(13f))
            lineTo(x = x(62f), y = y(23f))
            lineTo(x = x(55f), y = y(10f))
            lineTo(x = x(49f), y = y(23f))
        }
        lineTo(x = x(40f), y = y(4f))
        close()
    }
}

private fun unlimitedGemPath(
    scale: Float,
    offsetX: Float,
    offsetY: Float,
    left: Boolean,
): Path {
    fun x(value: Float) = value * scale + offsetX
    fun y(value: Float) = value * scale + offsetY
    return Path().apply {
        moveTo(x = x(40f), y = y(17f))
        lineTo(x = x(if (left) 33f else 47f), y = y(23f))
        lineTo(x = x(if (left) 36f else 44f), y = y(33f))
        lineTo(x = x(40f), y = y(37f))
        close()
    }
}

@Composable
private fun RiskHeatmap() {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .width(72.dp)
            .height(44.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        HeatLevels.chunked(7).forEach { row ->
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                row.forEach { level ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .background(
                                color = heatLevelColor(level = level, scheme = scheme),
                                shape = RoundedCornerShape(2.dp),
                            ),
                    )
                }
            }
        }
    }
}

private fun heatLevelColor(
    level: Int,
    scheme: ColorScheme,
) = when (level) {
    1 -> scheme.primary.copy(alpha = 0.28f)
    2 -> scheme.primary.copy(alpha = 0.55f)
    3 -> scheme.primary
    4 -> scheme.primary
    else -> scheme.onSurface.copy(alpha = 0.10f)
}

@Composable
private fun AbstinenceBars() {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .width(72.dp)
            .height(44.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        BarHeights.forEachIndexed { index, heightFraction ->
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height((46f * heightFraction).dp)
                    .background(
                        color = when (index) {
                            4 -> scheme.primary
                            5 -> scheme.primary.copy(alpha = 0.60f)
                            else -> scheme.onSurface.copy(alpha = 0.22f)
                        },
                        shape = RoundedCornerShape(
                            topStart = 3.dp,
                            topEnd = 3.dp,
                            bottomStart = 1.dp,
                            bottomEnd = 1.dp,
                        ),
                    ),
            )
        }
    }
}

@Composable
private fun WidgetMini() {
    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(11.dp)
    Column(
        modifier = Modifier
            .width(72.dp)
            .height(44.dp)
            .clip(shape)
            .background(scheme.surfaceContainerLow)
            .padding(7.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        WidgetMiniRow()
        WidgetMiniRow()
    }
}

@Composable
private fun WidgetMiniRow() {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Box(
            modifier = Modifier
                .size(12.dp)
                .background(
                    color = scheme.primary.copy(alpha = 0.80f),
                    shape = CircleShape,
                ),
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(3.dp)
                .background(
                    color = scheme.onSurface.copy(alpha = 0.09f),
                    shape = RoundedCornerShape(9.dp),
                ),
        )
    }
}
