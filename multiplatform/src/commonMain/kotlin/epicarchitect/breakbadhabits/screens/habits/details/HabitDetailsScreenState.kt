package epicarchitect.breakbadhabits.screens.habits.details

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import epicarchitect.breakbadhabits.database.Habit
import epicarchitect.breakbadhabits.database.HabitEventRecord
import epicarchitect.breakbadhabits.datetime.toLocalDateRange
import epicarchitect.breakbadhabits.datetime.toLocalDateTimeRange
import epicarchitect.breakbadhabits.habits.HabitsStateHolder
import epicarchitect.breakbadhabits.habits.failedRanges
import epicarchitect.breakbadhabits.habits.rememberHabit
import epicarchitect.breakbadhabits.habits.timeRange
import epicarchitect.breakbadhabits.infrastructure.AppTimeZone
import epicarchitect.breakbadhabits.math.ranges.ascended
import epicarchitect.breakbadhabits.uikit.RiskMapData
import kotlinx.datetime.LocalDate
import kotlin.time.Clock
import kotlin.time.Instant
import kotlin.uuid.Uuid

@Immutable
data class HabitDetailsScreenState(
    val habit: Habit,
    val habitEventRecords: List<HabitEventRecord>,
    val lastEventEndTime: Instant?,
    val calendarRanges: List<ClosedRange<LocalDate>>,
    val failedRanges: List<ClosedRange<Instant>>,
    val riskMap: RiskMapData?,
)

@Composable
fun rememberHabitDetailsScreenState(habitId: Uuid): HabitDetailsScreenState {
    val habit = rememberHabit(habitId)
    val allEventRecords = HabitsStateHolder.habitEventRecords.collectAsStateWithLifecycle().value
    val eventRecords = remember(allEventRecords, habitId) {
        allEventRecords.filter { it.habitId == habitId }
    }

    val failedRanges = remember(eventRecords) { eventRecords.failedRanges() }
    val lastEventEndTime = remember(eventRecords) { eventRecords.maxOfOrNull { it.endTime } }
    val calendarRanges = remember(eventRecords) {
        eventRecords.map {
            it.timeRange().toLocalDateTimeRange(AppTimeZone).toLocalDateRange().ascended()
        }
    }

    val riskMap = remember(eventRecords) {
        buildHabitRiskMapData(
            records = eventRecords,
            timeZone = AppTimeZone,
            currentTime = Clock.System.now(),
        )
    }

    return remember(
        habit,
        eventRecords,
        lastEventEndTime,
    ) {
        HabitDetailsScreenState(
            habit = habit,
            habitEventRecords = eventRecords,
            lastEventEndTime = lastEventEndTime,
            calendarRanges = calendarRanges,
            failedRanges = failedRanges,
            riskMap = riskMap,
        )
    }
}
