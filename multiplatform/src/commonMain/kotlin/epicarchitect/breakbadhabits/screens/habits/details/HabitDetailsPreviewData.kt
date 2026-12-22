package epicarchitect.breakbadhabits.screens.habits.details

import epicarchitect.breakbadhabits.database.Habit
import epicarchitect.breakbadhabits.database.HabitEventRecord
import epicarchitect.breakbadhabits.uikit.RiskMapData
import kotlinx.datetime.LocalDate
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.uuid.Uuid

internal val previewHabit = Habit(
    id = Uuid.random(),
    name = "Курение",
    iconId = 0,
)

internal fun previewHabitState(): HabitDetailsScreenState {
    val now = Clock.System.now()
    return HabitDetailsScreenState(
        habit = previewHabit,
        habitEventRecords = listOf(
            HabitEventRecord(
                id = Uuid.random(),
                habitId = previewHabit.id,
                startTime = now - 20.days,
                endTime = now - 20.days + 2.hours,
                eventCount = 1,
                comment = "После кофе",
            ),
        ),
        lastEventEndTime = now - 20.days + 2.hours,
        calendarRanges = listOf(
            LocalDate(year = 2026, month = 11, day = 3)..LocalDate(year = 2026, month = 11, day = 4),
            LocalDate(year = 2026, month = 11, day = 12)..LocalDate(year = 2026, month = 11, day = 13),
        ),
        failedRanges = listOf(
            now - 60.days..now - 60.days + 2.hours,
            now - 45.days..now - 45.days + 3.hours,
            now - 20.days..now - 20.days + 2.hours,
        ),
        riskMap = RiskMapData(
            highlightedCells = mapOf(9 to 3, 12 to 2, 20 to 1),
            maxCount = 3,
        ),
    )
}
