package epicarchitect.breakbadhabits.uikit

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import epicarchitect.breakbadhabits.format.Accuracy
import epicarchitect.breakbadhabits.format.formatted
import epicarchitect.breakbadhabits.resources.Res
import epicarchitect.breakbadhabits.resources.abstinence_chart_attempts
import epicarchitect.breakbadhabits.resources.abstinence_chart_average
import epicarchitect.breakbadhabits.resources.abstinence_chart_now
import epicarchitect.breakbadhabits.resources.abstinence_chart_record
import epicarchitect.breakbadhabits.resources.abstinence_chart_record_reached
import epicarchitect.breakbadhabits.resources.abstinence_chart_until_record
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.seconds

private val HistogramBarShape = RoundedCornerShape(
    topStart = 7.dp,
    topEnd = 7.dp,
    bottomStart = 3.dp,
    bottomEnd = 3.dp,
)
private val HistogramBarWidth = 40.dp
private val HistogramBarGap = 8.dp
private val HistogramChartLabelSpace = 30.dp
private val HistogramBarLabelGap = 4.dp
private val HistogramBarLabelSpacing = 2.dp
private val HistogramChartHeight = 170.dp

internal data class HistogramStats(
    val maxValue: Float,
    val recordIndex: Int,
    val average: Double,
)

internal fun histogramStats(values: List<Float>): HistogramStats {
    var maxValue = 0f
    var recordIndex = 0
    var sum = 0.0
    values.forEachIndexed { index, value ->
        if (value > maxValue) {
            maxValue = value
            recordIndex = index
        }
        sum += value
    }
    return HistogramStats(
        maxValue = maxValue,
        recordIndex = recordIndex,
        average = sum / values.size,
    )
}

@Composable
fun HistogramContent(
    values: List<Float>,
    modifier: Modifier = Modifier,
    chartHeight: Dp = HistogramChartHeight,
    summaryContainerColor: Color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.04f),
) {
    val stats = histogramStats(values)
    val currentValue = values.last()
    val currentIsRecord = currentValue >= stats.maxValue
    val recordIndex = if (currentIsRecord) values.lastIndex else stats.recordIndex
    val recordText = stats.maxValue.toInt().seconds.formatted(Accuracy.DAYS)
    val averageText = stats.average.toInt().seconds.formatted(Accuracy.DAYS)
    val insightText = if (currentIsRecord) {
        stringResource(Res.string.abstinence_chart_record_reached)
    } else {
        stringResource(
            Res.string.abstinence_chart_until_record,
            (stats.maxValue - currentValue).toInt().seconds.formatted(Accuracy.HOURS),
        )
    }

    Column(modifier = modifier) {
        HistogramInsight(
            modifier = Modifier.padding(horizontal = 18.dp),
            text = insightText,
        )

        Spacer(Modifier.height(10.dp))

        HistogramChart(
            modifier = Modifier.fillMaxWidth(),
            values = values,
            maxValue = stats.maxValue,
            recordIndex = recordIndex,
            chartHeight = chartHeight,
        )

        Spacer(Modifier.height(14.dp))

        HistogramSummary(
            modifier = Modifier.padding(horizontal = 18.dp),
            recordText = recordText,
            averageText = averageText,
            attemptsCount = values.size,
            containerColor = summaryContainerColor,
        )
    }
}

@Composable
private fun HistogramInsight(
    text: String,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(5.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = text,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

@Composable
private fun HistogramChart(
    values: List<Float>,
    maxValue: Float,
    recordIndex: Int,
    chartHeight: Dp,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    val normalizedMaxValue = maxValue.coerceAtLeast(1f)
    val barMaxHeight = chartHeight - HistogramChartLabelSpace
    val labelLineHeight = with(LocalDensity.current) {
        MaterialTheme.typography.labelSmall.lineHeight.toPx().toDp()
    }
    val labelSpace = labelLineHeight * 3f + HistogramBarLabelGap + HistogramBarLabelSpacing

    Box(
        modifier = modifier.height(barMaxHeight + labelSpace),
    ) {
        LazyRow(
            modifier = Modifier.fillMaxSize(),
            state = listState,
            reverseLayout = true,
            contentPadding = PaddingValues(horizontal = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(
                space = HistogramBarGap,
                alignment = Alignment.End,
            ),
            verticalAlignment = Alignment.Bottom,
        ) {
            items(
                count = values.size,
                contentType = { "histogram_bar" },
            ) { index ->
                val originalIndex = values.lastIndex - index
                val value = values[originalIndex]

                HistogramBar(
                    value = value,
                    maxValue = normalizedMaxValue,
                    maxHeight = barMaxHeight,
                    isCurrent = originalIndex == values.lastIndex,
                    isRecord = originalIndex == recordIndex,
                )
            }
        }
    }
}

@Composable
private fun HistogramBar(
    value: Float,
    maxValue: Float,
    maxHeight: Dp,
    isCurrent: Boolean,
    isRecord: Boolean,
) {
    val colorScheme = MaterialTheme.colorScheme
    val ratio = (value / maxValue).coerceIn(minimumValue = 0f, maximumValue = 1f)
    val barHeight = maxOf(a = 2.dp, b = maxHeight * ratio)
    val label = value.toInt().seconds.formatted(Accuracy.HOURS)
    val labelColor = if (isCurrent || isRecord) {
        colorScheme.primary
    } else {
        colorScheme.onSurface.copy(alpha = 0.55f)
    }
    val barBrush = remember(colorScheme, isCurrent, isRecord) {
        histogramBarBrush(
            colors = colorScheme,
            isCurrent = isCurrent,
            isRecord = isRecord,
        )
    }

    Box(
        modifier = Modifier
            .width(HistogramBarWidth)
            .fillMaxHeight(),
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .width(HistogramBarWidth)
                .height(barHeight)
                .clip(HistogramBarShape)
                .background(barBrush)
                .then(
                    if (isRecord) {
                        Modifier.border(
                            width = 1.dp,
                            color = colorScheme.primary.copy(alpha = 0.25f),
                            shape = HistogramBarShape,
                        )
                    } else {
                        Modifier
                    },
                ),
        )

        HistogramBarLabels(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = barHeight + HistogramBarLabelGap),
            label = label,
            isCurrent = isCurrent,
            isRecord = isRecord,
            labelColor = labelColor,
        )
    }
}

private fun histogramBarBrush(
    colors: ColorScheme,
    isCurrent: Boolean,
    isRecord: Boolean,
) = when {
    isCurrent -> Brush.verticalGradient(
        listOf(colors.primary.copy(alpha = 0.85f), colors.primary),
    )

    isRecord -> Brush.verticalGradient(
        listOf(
            colors.primary.copy(alpha = 0.38f),
            colors.primary.copy(alpha = 0.1f),
        ),
    )

    else -> Brush.verticalGradient(
        listOf(
            colors.onSurface.copy(alpha = 0.32f),
            colors.onSurface.copy(alpha = 0.12f),
        ),
    )
}

@Composable
private fun HistogramBarLabels(
    label: String,
    isCurrent: Boolean,
    isRecord: Boolean,
    labelColor: Color,
    modifier: Modifier = Modifier,
) {
    val labelStyle = MaterialTheme.typography.labelSmall

    Column(
        modifier = modifier.width(HistogramBarWidth),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(HistogramBarLabelSpacing),
    ) {
        if (isCurrent) {
            Text(
                modifier = Modifier.wrapContentWidth(
                    align = Alignment.CenterHorizontally,
                    unbounded = true,
                ),
                text = stringResource(Res.string.abstinence_chart_now),
                color = MaterialTheme.colorScheme.primary,
                style = labelStyle,
                maxLines = 1,
                softWrap = false,
                textAlign = TextAlign.Center,
            )
        }

        Text(
            modifier = Modifier.wrapContentWidth(
                align = Alignment.CenterHorizontally,
                unbounded = true,
            ),
            text = if (isRecord) "★ $label" else label,
            color = labelColor,
            style = labelStyle,
            fontWeight = if (isCurrent || isRecord) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Visible,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun HistogramSummary(
    recordText: String,
    averageText: String,
    attemptsCount: Int,
    containerColor: Color,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .clip(MaterialTheme.shapes.medium)
            .background(containerColor)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        HistogramSummaryItem(
            modifier = Modifier.weight(1f),
            label = stringResource(Res.string.abstinence_chart_record),
            value = recordText,
            highlighted = true,
        )

        HistogramSummaryDivider()

        HistogramSummaryItem(
            modifier = Modifier.weight(1f),
            label = stringResource(Res.string.abstinence_chart_average),
            value = averageText,
        )

        HistogramSummaryDivider()

        HistogramSummaryItem(
            modifier = Modifier.weight(1f),
            label = stringResource(Res.string.abstinence_chart_attempts),
            value = attemptsCount.toString(),
        )
    }
}

@Composable
private fun HistogramSummaryItem(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
) {
    val colorScheme = MaterialTheme.colorScheme

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            if (highlighted) {
                Text(
                    text = "★",
                    color = colorScheme.primary,
                    style = MaterialTheme.typography.labelSmall,
                )
                Spacer(Modifier.width(3.dp))
            }

            Text(
                text = label.uppercase(),
                color = colorScheme.onSurface.copy(alpha = 0.55f),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.6.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Spacer(Modifier.height(3.dp))

        Text(
            text = value,
            color = colorScheme.onSurface,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
    }
}

@Composable
private fun HistogramSummaryDivider() {
    Box(
        modifier = Modifier
            .width(1.dp)
            .fillMaxHeight()
            .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
    )
}

@Preview(locale = "en")
@Preview(locale = "ru")
@Preview(locale = "en", fontScale = 1.5f)
@Preview(locale = "ru", fontScale = 1.5f)
@Composable
private fun HistogramContentPreview() {
    PreviewTheme {
        HistogramContent(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            values = listOf(3, 8, 5, 10, 7, 4, 9, 12, 6).map { it.hours.inWholeSeconds.toFloat() },
        )
    }
}
