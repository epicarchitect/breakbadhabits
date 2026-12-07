package epicarchitect.breakbadhabits.screens.habits.details

data class RiskMapSummaryLabels(
    val prefix: String,
    val zonePattern: String,
    val conjunction: String,
    val dayNames: List<String>,
    val periodNames: List<String>,
)

fun buildRiskMapSummary(
    riskMap: HabitRiskMapData,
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
