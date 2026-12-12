package epicarchitect.breakbadhabits.database.migrations

import androidx.room3.migration.Migration
import androidx.sqlite.SQLiteConnection
import kotlin.uuid.Uuid

val MIGRATION_1_2 = object : Migration(startVersion = 1, endVersion = 2) {
    override suspend fun migrate(connection: SQLiteConnection) {
        val habits = connection.readLegacyHabits()
        val eventRecords = connection.readLegacyEventRecords()

        connection.dropLegacyTables()
        connection.createSchema()

        val habitIds = connection.insertHabits(habits)
        connection.insertEventRecords(eventRecords = eventRecords, habitIds = habitIds)
    }
}

private fun SQLiteConnection.readLegacyHabits(): List<LegacyHabit> {
    val habits = mutableListOf<LegacyHabit>()
    prepare("SELECT id, name, iconId FROM Habit").use { statement ->
        while (statement.step()) {
            habits += LegacyHabit(
                id = statement.getLong(0),
                name = statement.getText(1),
                iconId = statement.getLong(2),
            )
        }
    }
    return habits
}

private fun SQLiteConnection.readLegacyEventRecords(): List<LegacyHabitEventRecord> {
    val eventRecords = mutableListOf<LegacyHabitEventRecord>()
    prepare(
        "SELECT id, habitId, startTime, endTime, eventCount, comment FROM HabitEventRecord",
    ).use { statement ->
        while (statement.step()) {
            eventRecords += LegacyHabitEventRecord(
                id = statement.getLong(0),
                habitId = statement.getLong(1),
                startTime = statement.getLong(2),
                endTime = statement.getLong(EndTimeColumn),
                eventCount = statement.getLong(EventCountColumn),
                comment = statement.getText(CommentColumn),
            )
        }
    }
    return eventRecords
}

private const val EndTimeColumn = 3
private const val EventCountColumn = 4
private const val CommentColumn = 5
private const val HabitIconBindIndex = 3
private const val EventStartBindIndex = 3
private const val EventEndBindIndex = 4
private const val EventCountBindIndex = 5
private const val EventCommentBindIndex = 6

private fun SQLiteConnection.dropLegacyTables() {
    exec("DROP TABLE IF EXISTS `HabitEventRecord`")
    exec("DROP TABLE IF EXISTS `Habit`")
}

private fun SQLiteConnection.createSchema() {
    exec(CreateHabitsTable)
    exec(CreateHabitEventRecordsTable)
    exec(CreateHabitEventRecordsIndex)
    exec(CreatePremiumStatusTable)
    exec(CreatePremiumOfferInfoTable)
    exec(CreateHabitWidgetsTable)
    exec(CreateHabitWidgetsIndex)
    exec(CreateAppSettingsTable)
}

private fun SQLiteConnection.insertHabits(habits: List<LegacyHabit>): Map<Long, String> {
    val habitIds = mutableMapOf<Long, String>()
    prepare(
        "INSERT INTO habits (id, name, iconId) VALUES (?, ?, ?)",
    ).use { statement ->
        habits.forEach { habit ->
            val newId = Uuid.generateV7().toString()
            habitIds[habit.id] = newId
            statement.bindText(index = 1, value = newId)
            statement.bindText(index = 2, value = habit.name)
            statement.bindLong(index = HabitIconBindIndex, value = habit.iconId)
            statement.step()
            statement.reset()
        }
    }
    return habitIds
}

private fun SQLiteConnection.insertEventRecords(
    eventRecords: List<LegacyHabitEventRecord>,
    habitIds: Map<Long, String>,
) {
    prepare(
        "INSERT INTO habit_event_records " +
            "(id, habitId, startTime, endTime, eventCount, comment) " +
            "VALUES (?, ?, ?, ?, ?, ?)",
    ).use { statement ->
        eventRecords.forEach { eventRecord ->
            val newHabitId = habitIds[eventRecord.habitId] ?: return@forEach
            statement.bindText(index = 1, value = Uuid.generateV7().toString())
            statement.bindText(index = 2, value = newHabitId)
            statement.bindLong(index = EventStartBindIndex, value = eventRecord.startTime)
            statement.bindLong(index = EventEndBindIndex, value = eventRecord.endTime)
            statement.bindLong(index = EventCountBindIndex, value = eventRecord.eventCount)
            statement.bindText(index = EventCommentBindIndex, value = eventRecord.comment)
            statement.step()
            statement.reset()
        }
    }
}

private data class LegacyHabit(
    val id: Long,
    val name: String,
    val iconId: Long,
)

private data class LegacyHabitEventRecord(
    val id: Long,
    val habitId: Long,
    val startTime: Long,
    val endTime: Long,
    val eventCount: Long,
    val comment: String,
)

private const val CreateHabitsTable = "CREATE TABLE IF NOT EXISTS `habits` " +
    "(`id` TEXT NOT NULL, `name` TEXT NOT NULL, `iconId` INTEGER NOT NULL, PRIMARY KEY(`id`))"

private const val CreateHabitEventRecordsTable =
    "CREATE TABLE IF NOT EXISTS `habit_event_records` " +
        "(`id` TEXT NOT NULL, `habitId` TEXT NOT NULL, `startTime` INTEGER NOT NULL, " +
        "`endTime` INTEGER NOT NULL, `eventCount` INTEGER NOT NULL, `comment` TEXT NOT NULL, " +
        "PRIMARY KEY(`id`), FOREIGN KEY(`habitId`) REFERENCES `habits`(`id`) " +
        "ON UPDATE NO ACTION ON DELETE CASCADE)"

private const val CreateHabitEventRecordsIndex =
    "CREATE INDEX IF NOT EXISTS `index_habit_event_records_habitId_endTime` " +
        "ON `habit_event_records` (`habitId`, `endTime`)"

private const val CreatePremiumStatusTable =
    "CREATE TABLE IF NOT EXISTS `premium_status` " +
        "(`expiresAt` INTEGER NOT NULL, `id` INTEGER NOT NULL, PRIMARY KEY(`id`))"

private const val CreatePremiumOfferInfoTable =
    "CREATE TABLE IF NOT EXISTS `premium_offer_info` " +
        "(`id` TEXT NOT NULL, `dismissTime` INTEGER NOT NULL, PRIMARY KEY(`id`))"

private const val CreateHabitWidgetsTable =
    "CREATE TABLE IF NOT EXISTS `habit_widgets` " +
        "(`systemId` INTEGER NOT NULL, `habitIds` TEXT NOT NULL, " +
        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL)"

private const val CreateHabitWidgetsIndex =
    "CREATE UNIQUE INDEX IF NOT EXISTS `index_habit_widgets_systemId` " +
        "ON `habit_widgets` (`systemId`)"

private const val CreateAppSettingsTable =
    "CREATE TABLE IF NOT EXISTS `app_settings` " +
        "(`id` INTEGER NOT NULL, `habitOrder` TEXT NOT NULL, PRIMARY KEY(`id`))"

private fun SQLiteConnection.exec(sql: String) {
    prepare(sql).use { statement ->
        statement.step()
    }
}
