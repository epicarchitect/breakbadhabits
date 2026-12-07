package epicarchitect.breakbadhabits.screens.habits.eventRecords.editing

import epicarchitect.breakbadhabits.database.Habit
import epicarchitect.breakbadhabits.database.HabitEventRecord
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant
import kotlin.uuid.Uuid

class HabitEventRecordEditingStateTest {

    private val habit = Habit(
        id = Uuid.random(),
        name = "Smoking",
        iconId = 0,
    )
    private val start = Instant.fromEpochSeconds(1_000_000)
    private val end = start + 30.minutes

    @Test
    fun savedValuesRestoreCreationDraft() {
        val state = HabitEventRecordEditingScreenState(
            initialRecord = null,
            habit = habit,
            defaultTimeRange = start..end,
        ).apply {
            timeRange = (start + 5.minutes)..(end + 5.minutes)
            eventCount = 7
            comment = "draft"
        }

        val restored = habitEventRecordEditingStateFromSavedValues(
            savedValues = state.toSavedValues(),
            habit = habit,
            initialRecord = null,
        )

        assertEquals(state.timeRange, restored.timeRange)
        assertEquals(7, restored.eventCount)
        assertEquals("draft", restored.comment)
        assertEquals(habit, restored.habit)
        assertNull(restored.initialRecord)
    }

    @Test
    fun savedValuesRestoreEditingDraft() {
        val record = HabitEventRecord(
            id = Uuid.random(),
            habitId = habit.id,
            startTime = start,
            endTime = end,
            eventCount = 2,
            comment = "original",
        )
        val state = HabitEventRecordEditingScreenState(
            initialRecord = record,
            habit = habit,
            defaultTimeRange = start..end,
        ).apply {
            timeRange = start..(start + 1.hours)
            eventCount = 3
            comment = "edited"
        }

        val restored = habitEventRecordEditingStateFromSavedValues(
            savedValues = state.toSavedValues(),
            habit = habit,
            initialRecord = record,
        )

        assertEquals(state.timeRange, restored.timeRange)
        assertEquals(3, restored.eventCount)
        assertEquals("edited", restored.comment)
        assertEquals(record, restored.initialRecord)
    }

    @Test
    fun savedValuesContainOnlyStablePrimitiveTypes() {
        val state = HabitEventRecordEditingScreenState(
            initialRecord = null,
            habit = habit,
            defaultTimeRange = start..end,
        )

        val savedValues = state.toSavedValues()

        assertEquals(
            listOf(start.toEpochMilliseconds(), end.toEpochMilliseconds(), 1, ""),
            savedValues,
        )
    }
}
