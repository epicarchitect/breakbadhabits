package epicarchitect.breakbadhabits.screens.habits.eventRecords.editing

import epicarchitect.breakbadhabits.habits.HabitsRules
import epicarchitect.breakbadhabits.habits.checkHabitEventComment
import epicarchitect.breakbadhabits.habits.checkHabitEventRecordTimeRange
import epicarchitect.breakbadhabits.infrastructure.AppDatabase
import kotlin.time.Clock
import kotlin.uuid.Uuid

suspend fun saveHabitEventRecord(state: HabitEventRecordEditingScreenState): Boolean {
    if (!validateHabitEventRecord(state)) return false

    if (state.initialRecord == null) {
        AppDatabase.habitEventRecordsDao.insert(
            id = Uuid.generateV7(),
            habitId = state.habit.id,
            startTime = state.timeRange.start,
            endTime = state.timeRange.endInclusive,
            eventCount = state.eventCount,
            comment = state.comment.trim(),
        )
    } else {
        AppDatabase.habitEventRecordsDao.update(
            id = state.initialRecord.id,
            startTime = state.timeRange.start,
            endTime = state.timeRange.endInclusive,
            eventCount = state.eventCount,
            comment = state.comment.trim(),
        )
    }

    return true
}

private fun validateHabitEventRecord(state: HabitEventRecordEditingScreenState): Boolean {
    state.commentError = checkHabitEventComment(
        comment = state.comment,
        maxLength = HabitsRules.MAX_EVENT_COMMENT_LENGTH,
    )
    if (state.commentError != null) return false

    state.timeRangeError = checkHabitEventRecordTimeRange(
        timeRange = state.timeRange,
        currentTime = Clock.System.now(),
    )
    return state.timeRangeError == null
}
