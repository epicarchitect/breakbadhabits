package epicarchitect.breakbadhabits.screens.premium

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import epicarchitect.breakbadhabits.resources.Res
import epicarchitect.breakbadhabits.resources.paywall_feature_histogram_subtitle
import epicarchitect.breakbadhabits.resources.paywall_feature_histogram_title
import epicarchitect.breakbadhabits.resources.paywall_feature_risk_subtitle
import epicarchitect.breakbadhabits.resources.paywall_feature_risk_title
import epicarchitect.breakbadhabits.resources.paywall_feature_widget_subtitle
import epicarchitect.breakbadhabits.resources.paywall_feature_widget_title
import org.jetbrains.compose.resources.stringResource

private val HeatLevels = listOf(
    0, 1, 0, 2, 0, 0, 1,
    1, 0, 2, 3, 1, 0, 0,
    1, 2, 0, 3, 4, 2, 0,
    1, 0, 2, 1, 0, 1, 0,
)

private val BarHeights = listOf(0.20f, 0.38f, 0.27f, 0.56f, 0.92f, 0.48f, 0.35f)
private val PaywallFeatureRowMinHeight = 74.dp

internal enum class PaywallFeature {
    Histogram,
    RiskMap,
    Widget,
}

@Composable
internal fun PaywallFeatureList(
    onFeatureClick: (PaywallFeature) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier = modifier.fillMaxWidth(),
    ) {
        PaywallFeatureRow(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = PaywallFeatureRowMinHeight),
            title = stringResource(Res.string.paywall_feature_histogram_title),
            subtitle = stringResource(Res.string.paywall_feature_histogram_subtitle),
            onClick = { onFeatureClick(PaywallFeature.Histogram) },
            visual = { AbstinenceBars() },
        )
        HorizontalDivider(
            modifier = Modifier.padding(horizontal = 16.dp),
            color = scheme.outlineVariant.copy(alpha = 0.50f),
            thickness = 1.dp,
        )
        PaywallFeatureRow(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = PaywallFeatureRowMinHeight),
            title = stringResource(Res.string.paywall_feature_risk_title),
            subtitle = stringResource(Res.string.paywall_feature_risk_subtitle),
            onClick = { onFeatureClick(PaywallFeature.RiskMap) },
            visual = { RiskHeatmap() },
        )
        HorizontalDivider(
            modifier = Modifier.padding(horizontal = 16.dp),
            color = scheme.outlineVariant.copy(alpha = 0.50f),
            thickness = 1.dp,
        )
        PaywallFeatureRow(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = PaywallFeatureRowMinHeight),
            title = stringResource(Res.string.paywall_feature_widget_title),
            subtitle = stringResource(Res.string.paywall_feature_widget_subtitle),
            onClick = { onFeatureClick(PaywallFeature.Widget) },
            visual = { WidgetMini() },
        )
    }
}

@Composable
private fun PaywallFeatureRow(
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    visual: @Composable () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 6.dp),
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
    val shape = MaterialTheme.shapes.extraSmall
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
                    shape = CircleShape,
                ),
        )
    }
}
