package epicarchitect.breakbadhabits.database.migrations

import androidx.room3.migration.Migration
import androidx.sqlite.SQLiteConnection
import kotlin.uuid.Uuid

val MIGRATION_1_2 = object : Migration(1, 2) {
    override suspend fun migrate(connection: SQLiteConnection) {
        val habits = connection.readLegacyHabits()
        val eventRecords = connection.readLegacyEventRecords()

        connection.dropLegacyTables()
        connection.createSchema()

        val habitIds = connection.insertHabits(habits)
        connection.insertEventRecords(eventRecords, habitIds)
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
                endTime = statement.getLong(END_TIME_COLUMN),
                eventCount = statement.getLong(EVENT_COUNT_COLUMN),
                comment = statement.getText(COMMENT_COLUMN),
            )
        }
    }
    return eventRecords
}

private const val END_TIME_COLUMN = 3
private const val EVENT_COUNT_COLUMN = 4
private const val COMMENT_COLUMN = 5
private const val HABIT_ICON_BIND_INDEX = 3
private const val EVENT_START_BIND_INDEX = 3
private const val EVENT_END_BIND_INDEX = 4
private const val EVENT_COUNT_BIND_INDEX = 5
private const val EVENT_COMMENT_BIND_INDEX = 6

private fun SQLiteConnection.dropLegacyTables() {
    exec("DROP TABLE IF EXISTS `HabitEventRecord`")
    exec("DROP TABLE IF EXISTS `Habit`")
}

private fun SQLiteConnection.createSchema() {
    exec(CREATE_HABITS_TABLE)
    exec(CREATE_HABIT_EVENT_RECORDS_TABLE)
    exec(CREATE_HABIT_EVENT_RECORDS_INDEX)
    exec(CREATE_PREMIUM_STATUS_TABLE)
    exec(CREATE_PREMIUM_OFFER_INFO_TABLE)
    exec(CREATE_HABIT_WIDGETS_TABLE)
    exec(CREATE_HABIT_WIDGETS_INDEX)
    exec(CREATE_APP_SETTINGS_TABLE)
}

private fun SQLiteConnection.insertHabits(habits: List<LegacyHabit>): Map<Long, String> {
    val habitIds = mutableMapOf<Long, String>()
    prepare(
        "INSERT INTO habits (id, name, iconId) VALUES (?, ?, ?)",
    ).use { statement ->
        habits.forEach { habit ->
            val newId = Uuid.generateV7().toString()
            habitIds[habit.id] = newId
            statement.bindText(1, newId)
            statement.bindText(2, habit.name)
            statement.bindLong(HABIT_ICON_BIND_INDEX, habit.iconId)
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
            statement.bindText(1, Uuid.generateV7().toString())
            statement.bindText(2, newHabitId)
            statement.bindLong(EVENT_START_BIND_INDEX, eventRecord.startTime)
            statement.bindLong(EVENT_END_BIND_INDEX, eventRecord.endTime)
            statement.bindLong(EVENT_COUNT_BIND_INDEX, eventRecord.eventCount)
            statement.bindText(EVENT_COMMENT_BIND_INDEX, eventRecord.comment)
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

private const val CREATE_HABITS_TABLE = "CREATE TABLE IF NOT EXISTS `habits` " +
    "(`id` TEXT NOT NULL, `name` TEXT NOT NULL, `iconId` INTEGER NOT NULL, PRIMARY KEY(`id`))"

private const val CREATE_HABIT_EVENT_RECORDS_TABLE =
    "CREATE TABLE IF NOT EXISTS `habit_event_records` " +
        "(`id` TEXT NOT NULL, `habitId` TEXT NOT NULL, `startTime` INTEGER NOT NULL, " +
        "`endTime` INTEGER NOT NULL, `eventCount` INTEGER NOT NULL, `comment` TEXT NOT NULL, " +
        "PRIMARY KEY(`id`), FOREIGN KEY(`habitId`) REFERENCES `habits`(`id`) " +
        "ON UPDATE NO ACTION ON DELETE CASCADE)"

private const val CREATE_HABIT_EVENT_RECORDS_INDEX =
    "CREATE INDEX IF NOT EXISTS `index_habit_event_records_habitId_endTime` " +
        "ON `habit_event_records` (`habitId`, `endTime`)"

private const val CREATE_PREMIUM_STATUS_TABLE =
    "CREATE TABLE IF NOT EXISTS `premium_status` " +
        "(`expiresAt` INTEGER NOT NULL, `id` INTEGER NOT NULL, PRIMARY KEY(`id`))"

private const val CREATE_PREMIUM_OFFER_INFO_TABLE =
    "CREATE TABLE IF NOT EXISTS `premium_offer_info` " +
        "(`id` TEXT NOT NULL, `dismissTime` INTEGER NOT NULL, PRIMARY KEY(`id`))"

private const val CREATE_HABIT_WIDGETS_TABLE =
    "CREATE TABLE IF NOT EXISTS `habit_widgets` " +
        "(`systemId` INTEGER NOT NULL, `habitIds` TEXT NOT NULL, " +
        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL)"

private const val CREATE_HABIT_WIDGETS_INDEX =
    "CREATE UNIQUE INDEX IF NOT EXISTS `index_habit_widgets_systemId` " +
        "ON `habit_widgets` (`systemId`)"

private const val CREATE_APP_SETTINGS_TABLE =
    "CREATE TABLE IF NOT EXISTS `app_settings` " +
        "(`id` INTEGER NOT NULL, `habitOrder` TEXT NOT NULL, PRIMARY KEY(`id`))"

private fun SQLiteConnection.exec(sql: String) {
    prepare(sql).use { statement ->
        statement.step()
    }
}
