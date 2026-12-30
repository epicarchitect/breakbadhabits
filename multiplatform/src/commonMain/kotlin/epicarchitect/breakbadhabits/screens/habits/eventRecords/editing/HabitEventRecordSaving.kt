package epicarchitect.breakbadhabits.screens.habits.eventRecords.editing

import epicarchitect.breakbadhabits.database.HabitEventRecord
import epicarchitect.breakbadhabits.habits.HabitsRules
import epicarchitect.breakbadhabits.infrastructure.AppDatabase
import kotlin.uuid.Uuid

suspend fun saveHabitEventRecord(state: HabitEventRecordEditingScreenState) {
    val comment = state.comment.trim().take(HabitsRules.MaxEventCommentLength)
    AppDatabase.habitEventRecordsDao.save(
        HabitEventRecord(
            id = state.initialRecord?.id ?: Uuid.generateV7(),
            habitId = state.habit.id,
            startTime = state.timeRange.start,
            endTime = state.timeRange.endInclusive,
            eventCount = state.eventCount,
            comment = comment,
        ),
    )
}
