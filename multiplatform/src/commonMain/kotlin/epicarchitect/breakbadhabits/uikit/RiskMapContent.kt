package epicarchitect.breakbadhabits.uikit

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import epicarchitect.breakbadhabits.habits.HabitGoalDays
import epicarchitect.breakbadhabits.resources.Res
import epicarchitect.breakbadhabits.resources.risk_map_day_fri
import epicarchitect.breakbadhabits.resources.risk_map_day_mon
import epicarchitect.breakbadhabits.resources.risk_map_day_sat
import epicarchitect.breakbadhabits.resources.risk_map_day_sun
import epicarchitect.breakbadhabits.resources.risk_map_day_thu
import epicarchitect.breakbadhabits.resources.risk_map_day_tue
import epicarchitect.breakbadhabits.resources.risk_map_day_wed
import epicarchitect.breakbadhabits.resources.risk_map_period_day
import epicarchitect.breakbadhabits.resources.risk_map_period_day_range
import epicarchitect.breakbadhabits.resources.risk_map_period_evening
import epicarchitect.breakbadhabits.resources.risk_map_period_evening_range
import epicarchitect.breakbadhabits.resources.risk_map_period_morning
import epicarchitect.breakbadhabits.resources.risk_map_period_morning_range
import epicarchitect.breakbadhabits.resources.risk_map_period_night
import epicarchitect.breakbadhabits.resources.risk_map_period_night_range
import epicarchitect.breakbadhabits.resources.risk_map_summary_and
import epicarchitect.breakbadhabits.resources.risk_map_summary_day_fri
import epicarchitect.breakbadhabits.resources.risk_map_summary_day_mon
import epicarchitect.breakbadhabits.resources.risk_map_summary_day_sat
import epicarchitect.breakbadhabits.resources.risk_map_summary_day_sun
import epicarchitect.breakbadhabits.resources.risk_map_summary_day_thu
import epicarchitect.breakbadhabits.resources.risk_map_summary_day_tue
import epicarchitect.breakbadhabits.resources.risk_map_summary_day_wed
import epicarchitect.breakbadhabits.resources.risk_map_summary_period_day
import epicarchitect.breakbadhabits.resources.risk_map_summary_period_evening
import epicarchitect.breakbadhabits.resources.risk_map_summary_period_morning
import epicarchitect.breakbadhabits.resources.risk_map_summary_period_night
import epicarchitect.breakbadhabits.resources.risk_map_summary_prefix
import epicarchitect.breakbadhabits.resources.risk_map_summary_zone_pattern
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

@Immutable
data class RiskMapData(
    val highlightedCells: Map<Int, Int>,
    val maxCount: Int,
)

data class RiskMapSummaryLabels(
    val prefix: String,
    val zonePattern: String,
    val conjunction: String,
    val dayNames: List<String>,
    val periodNames: List<String>,
)

fun buildRiskMapSummary(
    riskMap: RiskMapData,
    labels: RiskMapSummaryLabels,
): String {
    val cells = riskMap.highlightedCells.keys
    val periodGroups = cells
        .groupBy { it / 7 }
        .entries
        .sortedBy { it.key }
        .map { (period, indices) ->
            period to indices.map { it % 7 }.distinct().sorted()
        }
    val dayGroups = cells
        .groupBy { it % 7 }
        .entries
        .sortedBy { it.key }
        .map { (day, indices) ->
            day to indices.map { it / 7 }.distinct().sorted()
        }

    val groupTexts = if (periodGroups.size <= dayGroups.size) {
        periodGroups.map { (period, days) ->
            val dayText = joinLocalized(
                items = days.map { labels.dayNames[it] },
                conjunction = labels.conjunction,
            )
            labels.zonePattern
                .replace(oldValue = "%1\$s", newValue = dayText)
                .replace(oldValue = "%2\$s", newValue = labels.periodNames[period])
        }
    } else {
        dayGroups.map { (day, periods) ->
            val periodText = joinLocalized(
                items = periods.map { labels.periodNames[it] },
                conjunction = labels.conjunction,
            )
            labels.zonePattern
                .replace(oldValue = "%1\$s", newValue = labels.dayNames[day])
                .replace(oldValue = "%2\$s", newValue = periodText)
        }
    }

    return "${labels.prefix} ${joinLocalized(items = groupTexts, conjunction = labels.conjunction)}."
}

fun riskMapSummaryHighlightRanges(
    text: String,
    labels: RiskMapSummaryLabels,
): List<IntRange> {
    val ranges = mutableListOf<IntRange>()
    (labels.dayNames + labels.periodNames)
        .distinct()
        .forEach { word ->
            var start = text.indexOf(word)
            while (start >= 0) {
                ranges += start until start + word.length
                start = text.indexOf(string = word, startIndex = start + word.length)
            }
        }
    return ranges.sortedBy { it.first }
}

private fun joinLocalized(
    items: List<String>,
    conjunction: String,
) = when (items.size) {
    0 -> ""
    1 -> items.first()
    2 -> "${items[0]} $conjunction ${items[1]}"
    else -> items.dropLast(1).joinToString(", ") + " $conjunction " + items.last()
}

@Composable
fun RiskMapContent(
    riskMap: RiskMapData,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        RiskHeatmap(riskMap)
        Spacer(Modifier.height(12.dp))
        Text(
            text = riskMapSummary(riskMap),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun riskMapSummary(riskMap: RiskMapData): AnnotatedString {
    val labels = RiskMapSummaryLabels(
        prefix = stringResource(Res.string.risk_map_summary_prefix, HabitGoalDays),
        zonePattern = stringResource(Res.string.risk_map_summary_zone_pattern),
        conjunction = stringResource(Res.string.risk_map_summary_and),
        dayNames = listOf(
            stringResource(Res.string.risk_map_summary_day_mon),
            stringResource(Res.string.risk_map_summary_day_tue),
            stringResource(Res.string.risk_map_summary_day_wed),
            stringResource(Res.string.risk_map_summary_day_thu),
            stringResource(Res.string.risk_map_summary_day_fri),
            stringResource(Res.string.risk_map_summary_day_sat),
            stringResource(Res.string.risk_map_summary_day_sun),
        ),
        periodNames = listOf(
            stringResource(Res.string.risk_map_summary_period_morning),
            stringResource(Res.string.risk_map_summary_period_day),
            stringResource(Res.string.risk_map_summary_period_evening),
            stringResource(Res.string.risk_map_summary_period_night),
        ),
    )
    val text = buildRiskMapSummary(riskMap = riskMap, labels = labels)
    val highlightStyle = SpanStyle(
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.Bold,
    )
    return buildAnnotatedString {
        append(text)
        riskMapSummaryHighlightRanges(text = text, labels = labels).forEach { range ->
            addStyle(style = highlightStyle, start = range.first, end = range.last + 1)
        }
    }
}

@Composable
private fun RiskHeatmap(riskMap: RiskMapData) {
    val days = persistentListOf(
        Res.string.risk_map_day_mon,
        Res.string.risk_map_day_tue,
        Res.string.risk_map_day_wed,
        Res.string.risk_map_day_thu,
        Res.string.risk_map_day_fri,
        Res.string.risk_map_day_sat,
        Res.string.risk_map_day_sun,
    )
    val times = listOf(
        Res.string.risk_map_period_morning to Res.string.risk_map_period_morning_range,
        Res.string.risk_map_period_day to Res.string.risk_map_period_day_range,
        Res.string.risk_map_period_evening to Res.string.risk_map_period_evening_range,
        Res.string.risk_map_period_night to Res.string.risk_map_period_night_range,
    )

    val labelWidth = if (LocalDensity.current.fontScale >= 1.5f) 80.dp else 64.dp
    val cellHeight = with(LocalDensity.current) {
        (MaterialTheme.typography.labelMedium.lineHeight * 2).toPx().toDp()
    }.coerceAtLeast(34.dp)
    Column(Modifier.fillMaxWidth()) {
        RiskHeatmapHeader(days = days, labelWidth = labelWidth)
        Spacer(Modifier.height(4.dp))
        times.forEachIndexed { timeBucket, time ->
            RiskHeatmapRow(
                timeBucket = timeBucket,
                time = time,
                riskMap = riskMap,
                labelWidth = labelWidth,
                cellHeight = cellHeight,
            )
            Spacer(Modifier.height(4.dp))
        }
    }
}

@Composable
private fun RiskHeatmapHeader(
    days: ImmutableList<StringResource>,
    labelWidth: Dp,
) {
    val compactDayLabels = LocalDensity.current.fontScale >= 1.3f
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Spacer(Modifier.width(labelWidth))
        days.forEach { day ->
            val dayLabel = stringResource(day)
            Text(
                modifier = Modifier.weight(1f),
                text = if (compactDayLabels) dayLabel.take(2) else dayLabel,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

@Composable
private fun RiskHeatmapRow(
    timeBucket: Int,
    time: Pair<StringResource, StringResource>,
    riskMap: RiskMapData,
    labelWidth: Dp,
    cellHeight: Dp,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = cellHeight),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.width(labelWidth)) {
            Text(
                text = stringResource(time.first),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = stringResource(time.second),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
            )
        }
        repeat(7) { day ->
            val cellIndex = timeBucket * 7 + day
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(cellHeight)
                    .clip(RoundedCornerShape(4.dp))
                    .background(riskCellColor(count = riskMap.highlightedCells[cellIndex], riskMap = riskMap)),
            )
        }
    }
}

@Composable
@ReadOnlyComposable
private fun riskCellColor(
    count: Int?,
    riskMap: RiskMapData,
) = when {
    count == null -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.18f)

    count >= riskMap.maxCount -> MaterialTheme.colorScheme.primary

    else -> MaterialTheme.colorScheme.primary.copy(
        alpha = 0.24f + 0.5f * count.toFloat() / riskMap.maxCount,
    )
}

@Preview(locale = "en")
@Preview(locale = "ru")
@Preview(locale = "en", fontScale = 1.5f)
@Preview(locale = "ru", fontScale = 1.5f)
@Composable
private fun RiskMapContentPreview() {
    PreviewTheme {
        RiskMapContent(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            riskMap = RiskMapData(
                highlightedCells = mapOf(0 to 4, 1 to 2, 10 to 5, 11 to 3, 19 to 4),
                maxCount = 5,
            ),
        )
    }
}
