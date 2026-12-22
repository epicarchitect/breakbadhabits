package epicarchitect.breakbadhabits.screens.habits.details

import epicarchitect.breakbadhabits.database.HabitEventRecord
import epicarchitect.breakbadhabits.uikit.RiskMapData
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

private const val MinRiskZoneEvents = 2
private const val MaxHighlightedRiskCells = 5
private const val MinTotalEvents = 5
private const val MinSlipDays = 3
private val RiskMapWindow = 90.days

fun buildHabitRiskMapData(
    records: List<HabitEventRecord>,
    timeZone: TimeZone,
    currentTime: Instant,
): RiskMapData? {
    val windowStart = currentTime - RiskMapWindow
    val windowRecords = records.filter { it.startTime >= windowStart }
    val totalEvents = windowRecords.sumOf { it.eventCount }
    val slipDays = windowRecords
        .map { it.startTime.toLocalDateTime(timeZone).date }
        .toSet()

    if (windowRecords.isEmpty() || totalEvents < MinTotalEvents || slipDays.size < MinSlipDays) {
        return null
    }

    val cells = IntArray(28)
    val cellDates = Array(28) { mutableSetOf<LocalDate>() }
    windowRecords.forEach { record ->
        val localDateTime = record.startTime.toLocalDateTime(timeZone)
        val day = localDateTime.dayOfWeek.ordinal
        val timeBucket = when (localDateTime.hour) {
            in 6..11 -> 0
            in 12..17 -> 1
            in 18..23 -> 2
            else -> 3
        }
        val cellIndex = timeBucket * 7 + day
        cells[cellIndex] += record.eventCount
        cellDates[cellIndex] += localDateTime.date
    }

    val highlightedCells = cells.indices
        .filter { index -> cells[index] >= MinRiskZoneEvents }
        .sortedWith(
            compareByDescending<Int> { cells[it] }
                .thenByDescending { cellDates[it].size }
                .thenBy { it },
        )
        .take(MaxHighlightedRiskCells)
        .associateWith { cells[it] }

    return if (highlightedCells.isEmpty()) {
        null
    } else {
        RiskMapData(
            highlightedCells = highlightedCells,
            maxCount = highlightedCells.values.max(),
        )
    }
}
