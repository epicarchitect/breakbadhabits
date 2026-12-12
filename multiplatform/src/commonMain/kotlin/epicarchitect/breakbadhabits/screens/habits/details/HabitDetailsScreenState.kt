package epicarchitect.breakbadhabits.screens.habits.details

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import epicarchitect.breakbadhabits.database.Habit
import epicarchitect.breakbadhabits.database.HabitEventRecord
import epicarchitect.breakbadhabits.datetime.toLocalDateRange
import epicarchitect.breakbadhabits.datetime.toLocalDateTimeRange
import epicarchitect.breakbadhabits.habits.failedRanges
import epicarchitect.breakbadhabits.habits.timeRange
import epicarchitect.breakbadhabits.infrastructure.AppDatabase
import epicarchitect.breakbadhabits.infrastructure.AppTimeZone
import epicarchitect.breakbadhabits.math.ranges.ascended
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
    val riskMap: HabitRiskMapData?,
)

@Composable
fun rememberHabitDetailsScreenState(habitId: Uuid): HabitDetailsScreenState? {
    val habitState = remember(habitId) {
        AppDatabase.habitsDao.habitById(habitId)
    }.collectAsState(null)

    val eventRecordsState = remember(habitId) {
        AppDatabase.habitEventRecordsDao.recordsByHabitId(habitId)
    }.collectAsState(null)

    val lastRecordState = remember(habitId) {
        AppDatabase.habitEventRecordsDao.recordByHabitIdAndMaxEndTime(habitId)
    }.collectAsState(null)

    val habit = habitState.value
    val eventRecords = eventRecordsState.value
    if (habit == null || eventRecords == null) return null

    val failedRanges = remember(eventRecords) { eventRecords.failedRanges() }
    val lastEventEndTime = lastRecordState.value?.endTime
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
