package epicarchitect.breakbadhabits.screens.habits.details

import androidx.compose.runtime.Immutable
import epicarchitect.breakbadhabits.database.HabitEventRecord
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

@Immutable
data class HabitRiskMapData(
    val highlightedCells: Map<Int, Int>,
    val maxCount: Int,
)

private const val MIN_RISK_ZONE_EVENTS = 2
private const val MAX_HIGHLIGHTED_RISK_CELLS = 5
private const val MIN_TOTAL_EVENTS = 5
private const val MIN_SLIP_DAYS = 3
private val RiskMapWindow = 90.days

fun buildHabitRiskMapData(
    records: List<HabitEventRecord>,
    timeZone: TimeZone,
    currentTime: Instant,
): HabitRiskMapData? {
    val windowStart = currentTime - RiskMapWindow
    val windowRecords = records.filter { it.startTime >= windowStart }
    val totalEvents = windowRecords.sumOf { it.eventCount }
    val slipDays = windowRecords
        .map { it.startTime.toLocalDateTime(timeZone).date }
        .toSet()

    if (windowRecords.isEmpty() || totalEvents < MIN_TOTAL_EVENTS || slipDays.size < MIN_SLIP_DAYS) {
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
        .filter { index -> cells[index] >= MIN_RISK_ZONE_EVENTS }
        .sortedWith(
            compareByDescending<Int> { cells[it] }
                .thenByDescending { cellDates[it].size }
                .thenBy { it },
        )
        .take(MAX_HIGHLIGHTED_RISK_CELLS)
        .associateWith { cells[it] }

    return if (highlightedCells.isEmpty()) {
        null
    } else {
        HabitRiskMapData(
            highlightedCells = highlightedCells,
            maxCount = highlightedCells.values.max(),
        )
    }
}
