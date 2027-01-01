package epicarchitect.breakbadhabits.screens.habits.eventRecords.editing

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import epicarchitect.breakbadhabits.database.Habit
import epicarchitect.breakbadhabits.database.HabitEventRecord
import epicarchitect.breakbadhabits.habits.HabitsStateHolder
import epicarchitect.breakbadhabits.habits.rememberHabit
import epicarchitect.breakbadhabits.habits.timeRange
import kotlin.time.Clock
import kotlin.time.Instant
import kotlin.uuid.Uuid

private const val CommentSavedValueIndex = 3

class HabitEventRecordEditingScreenState(
    val initialRecord: HabitEventRecord?,
    val habit: Habit,
    defaultTimeRange: ClosedRange<Instant>,
) {
    var timeRange by mutableStateOf(initialRecord?.timeRange() ?: defaultTimeRange)
    var eventCount by mutableIntStateOf(initialRecord?.eventCount ?: 1)
    var comment by mutableStateOf(initialRecord?.comment ?: "")
}

@Composable
fun rememberHabitEventRecordEditingState(
    eventRecordId: Uuid?,
    habitId: Uuid,
): HabitEventRecordEditingScreenState {
    val habit = rememberHabit(habitId)
    val records = HabitsStateHolder.habitEventRecords.collectAsStateWithLifecycle().value

    return when (eventRecordId) {
        null -> rememberSaveable(
            habit,
            saver = habitEventRecordEditingStateSaver(
                habit = habit,
                initialRecord = null,
            ),
        ) {
            val now = Clock.System.now()
            HabitEventRecordEditingScreenState(
                initialRecord = null,
                habit = habit,
                defaultTimeRange = now..now,
            )
        }

        else -> {
            val eventRecord = remember(eventRecordId) {
                records.first { it.id == eventRecordId }
            }
            rememberSaveable(
                habit,
                eventRecord,
                saver = habitEventRecordEditingStateSaver(
                    habit = habit,
                    initialRecord = eventRecord,
                ),
            ) {
                HabitEventRecordEditingScreenState(
                    initialRecord = eventRecord,
                    habit = habit,
                    defaultTimeRange = eventRecord.startTime..eventRecord.endTime,
                )
            }
        }
    }
}

internal fun habitEventRecordEditingStateSaver(
    habit: Habit,
    initialRecord: HabitEventRecord?,
): Saver<HabitEventRecordEditingScreenState, List<Any>> = Saver(
    save = { state -> state.toSavedValues() },
    restore = { savedValues ->
        habitEventRecordEditingStateFromSavedValues(
            savedValues = savedValues,
            habit = habit,
            initialRecord = initialRecord,
        )
    },
)

internal fun HabitEventRecordEditingScreenState.toSavedValues(): List<Any> = listOf(
    timeRange.start.toEpochMilliseconds(),
    timeRange.endInclusive.toEpochMilliseconds(),
    eventCount,
    comment,
)

internal fun habitEventRecordEditingStateFromSavedValues(
    savedValues: List<Any>,
    habit: Habit,
    initialRecord: HabitEventRecord?,
): HabitEventRecordEditingScreenState {
    val start = Instant.fromEpochMilliseconds(savedValues[0] as Long)
    val end = Instant.fromEpochMilliseconds(savedValues[1] as Long)
    return HabitEventRecordEditingScreenState(
        initialRecord = initialRecord,
        habit = habit,
        defaultTimeRange = start..end,
    ).apply {
        timeRange = start..end
        eventCount = savedValues[2] as Int
        comment = savedValues[CommentSavedValueIndex] as String
    }
}
