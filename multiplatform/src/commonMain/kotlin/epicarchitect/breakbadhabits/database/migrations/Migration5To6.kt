package epicarchitect.breakbadhabits.database.migrations

import androidx.room3.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL
import kotlin.uuid.Uuid

class Migration5To6 : Migration(startVersion = 5, endVersion = 6) {
    override suspend fun migrate(connection: SQLiteConnection) {
        val habits = connection.readHabits()
        val eventRecords = connection.readEventRecords()
        val widgets = connection.readWidgets()

        connection.dropTables()
        connection.createSchema()

        connection.insertHabits(habits)
        connection.insertEventRecords(eventRecords)
        connection.insertWidgets(widgets)
    }
}

private fun SQLiteConnection.readHabits(): List<LegacyHabitV5> {
    val habits = mutableListOf<LegacyHabitV5>()
    prepare("SELECT id, name, iconId FROM habits").use { statement ->
        while (statement.step()) {
            habits += LegacyHabitV5(
                id = Uuid.parse(statement.getText(0)),
                name = statement.getText(1),
                iconId = statement.getLong(2),
            )
        }
    }
    return habits
}

private fun SQLiteConnection.readEventRecords(): List<LegacyEventRecordV5> {
    val eventRecords = mutableListOf<LegacyEventRecordV5>()
    prepare(
        "SELECT id, habitId, startTime, endTime, eventCount, comment FROM habit_event_records",
    ).use { statement ->
        while (statement.step()) {
            eventRecords += LegacyEventRecordV5(
                id = Uuid.parse(statement.getText(0)),
                habitId = Uuid.parse(statement.getText(1)),
                startTime = statement.getLong(2),
                endTime = statement.getLong(3),
                eventCount = statement.getLong(4),
                comment = statement.getText(5),
            )
        }
    }
    return eventRecords
}

private fun SQLiteConnection.readWidgets(): List<LegacyWidgetV5> {
    val widgets = mutableListOf<LegacyWidgetV5>()
    prepare("SELECT systemId, habitIds FROM habits_widgets").use { statement ->
        while (statement.step()) {
            widgets += LegacyWidgetV5(
                systemId = statement.getLong(0),
                habitIds = statement.getText(1),
            )
        }
    }
    return widgets
}

private fun SQLiteConnection.dropTables() {
    execSQL("DROP TABLE `habit_event_records`")
    execSQL("DROP TABLE `habits`")
    execSQL("DROP TABLE `habits_widgets`")
}

private fun SQLiteConnection.createSchema() {
    execSQL(CreateHabitsTable)
    execSQL(CreateHabitEventRecordsTable)
    execSQL(CreateHabitEventRecordsIndex)
    execSQL(CreateHabitsWidgetsTable)
}

private fun SQLiteConnection.insertHabits(habits: List<LegacyHabitV5>) {
    prepare(
        "INSERT INTO habits (id, name, iconId) VALUES (?, ?, ?)",
    ).use { statement ->
        habits.forEach { habit ->
            statement.bindBlob(index = 1, value = habit.id.toByteArray())
            statement.bindText(index = 2, value = habit.name)
            statement.bindLong(index = 3, value = habit.iconId)
            statement.step()
            statement.reset()
        }
    }
}

private fun SQLiteConnection.insertEventRecords(eventRecords: List<LegacyEventRecordV5>) {
    prepare(
        "INSERT INTO habit_event_records " +
            "(id, habitId, startTime, endTime, eventCount, comment) " +
            "VALUES (?, ?, ?, ?, ?, ?)",
    ).use { statement ->
        eventRecords.forEach { eventRecord ->
            statement.bindBlob(index = 1, value = eventRecord.id.toByteArray())
            statement.bindBlob(index = 2, value = eventRecord.habitId.toByteArray())
            statement.bindLong(index = 3, value = eventRecord.startTime)
            statement.bindLong(index = 4, value = eventRecord.endTime)
            statement.bindLong(index = 5, value = eventRecord.eventCount)
            statement.bindText(index = 6, value = eventRecord.comment)
            statement.step()
            statement.reset()
        }
    }
}

private fun SQLiteConnection.insertWidgets(widgets: List<LegacyWidgetV5>) {
    prepare(
        "INSERT INTO habits_widgets (systemId, habitIds) VALUES (?, ?)",
    ).use { statement ->
        widgets.forEach { widget ->
            statement.bindLong(index = 1, value = widget.systemId)
            statement.bindText(index = 2, value = widget.habitIds)
            statement.step()
            statement.reset()
        }
    }
}

private data class LegacyHabitV5(
    val id: Uuid,
    val name: String,
    val iconId: Long,
)

private data class LegacyEventRecordV5(
    val id: Uuid,
    val habitId: Uuid,
    val startTime: Long,
    val endTime: Long,
    val eventCount: Long,
    val comment: String,
)

private data class LegacyWidgetV5(
    val systemId: Long,
    val habitIds: String,
)

private const val CreateHabitsTable = "CREATE TABLE IF NOT EXISTS `habits` " +
    "(`id` BLOB NOT NULL, `name` TEXT NOT NULL, `iconId` INTEGER NOT NULL, PRIMARY KEY(`id`))"

private const val CreateHabitEventRecordsTable =
    "CREATE TABLE IF NOT EXISTS `habit_event_records` " +
        "(`id` BLOB NOT NULL, `habitId` BLOB NOT NULL, `startTime` INTEGER NOT NULL, " +
        "`endTime` INTEGER NOT NULL, `eventCount` INTEGER NOT NULL, `comment` TEXT NOT NULL, " +
        "PRIMARY KEY(`id`), FOREIGN KEY(`habitId`) REFERENCES `habits`(`id`) " +
        "ON UPDATE NO ACTION ON DELETE CASCADE )"

private const val CreateHabitEventRecordsIndex =
    "CREATE INDEX IF NOT EXISTS `index_habit_event_records_habitId_endTime` " +
        "ON `habit_event_records` (`habitId`, `endTime`)"

private const val CreateHabitsWidgetsTable =
    "CREATE TABLE IF NOT EXISTS `habits_widgets` " +
        "(`systemId` INTEGER NOT NULL, `habitIds` TEXT NOT NULL, PRIMARY KEY(`systemId`))"
