package epicarchitect.breakbadhabits.screens.habits.eventRecords.editing

import epicarchitect.breakbadhabits.habits.HabitsRules
import epicarchitect.breakbadhabits.infrastructure.AppDatabase
import kotlin.uuid.Uuid

suspend fun saveHabitEventRecord(state: HabitEventRecordEditingScreenState) {
    val comment = state.comment.trim().take(HabitsRules.MaxEventCommentLength)
    if (state.initialRecord == null) {
        AppDatabase.habitEventRecordsDao.insert(
            id = Uuid.generateV7(),
            habitId = state.habit.id,
            startTime = state.timeRange.start,
            endTime = state.timeRange.endInclusive,
            eventCount = state.eventCount,
            comment = comment,
        )
    } else {
        AppDatabase.habitEventRecordsDao.update(
            id = state.initialRecord.id,
            startTime = state.timeRange.start,
            endTime = state.timeRange.endInclusive,
            eventCount = state.eventCount,
            comment = comment,
        )
    }
}
