package epicarchitect.breakbadhabits.database

import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import epicarchitect.breakbadhabits.database.migrations.Migration5To6
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import platform.Foundation.NSFileManager
import platform.Foundation.NSTemporaryDirectory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.time.Instant
import kotlin.uuid.Uuid

@OptIn(ExperimentalForeignApi::class)
class Migration5To6Test {

    @Test
    fun migratesUuidColumnsAndWidgetKey() = runBlocking {
        val databasePath = NSTemporaryDirectory() + "migration-5-6-${Uuid.random()}.db"
        try {
            createVersion5Database(databasePath)
            val database = Room.databaseBuilder<AppDatabase>(databasePath)
                .setDriver(BundledSQLiteDriver())
                .setQueryCoroutineContext(Dispatchers.IO)
                .addMigrations(Migration5To6())
                .build()
            try {
                val habit = database.habitsDao.all().single()
                assertEquals(expected = LegacyHabitId, actual = habit.id)
                assertEquals(expected = "Smoking", actual = habit.name)
                assertEquals(expected = 3, actual = habit.iconId)

                val record = database.habitEventRecordsDao.records().single()
                assertEquals(expected = LegacyRecordId, actual = record.id)
                assertEquals(expected = LegacyHabitId, actual = record.habitId)
                assertEquals(expected = Instant.fromEpochSeconds(100), actual = record.startTime)
                assertEquals(expected = Instant.fromEpochSeconds(200), actual = record.endTime)
                assertEquals(expected = "note", actual = record.comment)

                val legacyWidget = assertNotNull(database.habitsWidgetDao.widgetBySystemId(42))
                assertEquals(expected = listOf(LegacyHabitId), actual = legacyWidget.habitIds)

                val secondHabitId = Uuid.random()
                database.habitsWidgetDao.save(
                    HabitsWidget(
                        systemId = 42,
                        habitIds = listOf(LegacyHabitId, secondHabitId),
                    ),
                )
                database.habitsWidgetDao.save(
                    HabitsWidget(
                        systemId = 43,
                        habitIds = listOf(secondHabitId),
                    ),
                )
                assertEquals(
                    expected = listOf(LegacyHabitId, secondHabitId),
                    actual = database.habitsWidgetDao.widgetBySystemId(42)?.habitIds,
                )
                assertEquals(
                    expected = 2,
                    actual = database.habitsWidgetDao.habitsWidgets().first().size,
                )
            } finally {
                database.close()
            }
        } finally {
            listOf(databasePath, "$databasePath-wal", "$databasePath-shm").forEach { path ->
                NSFileManager.defaultManager.removeItemAtPath(path = path, error = null)
            }
        }
    }
}

private val LegacyHabitId = Uuid.parse("11111111-2222-3333-4444-555555555555")
private val LegacyRecordId = Uuid.parse("aaaaaaaa-bbbb-cccc-dddd-eeeeeeeeeeee")

private fun createVersion5Database(databasePath: String) {
    BundledSQLiteDriver().open(databasePath).use { connection ->
        connection.execSQL(CreateHabitsTableV5)
        connection.execSQL(CreateHabitEventRecordsTableV5)
        connection.execSQL(CreateHabitEventRecordsIndexV5)
        connection.execSQL(CreatePremiumStatusTableV5)
        connection.execSQL(CreateOfferInfoTableV5)
        connection.execSQL(CreateHabitsWidgetsTableV5)
        connection.execSQL(CreateHabitsWidgetsIndexV5)
        connection.execSQL(CreateAppSettingsTableV5)
        connection.execSQL(
            "INSERT INTO habits (id, name, iconId) " +
                "VALUES ('$LegacyHabitId', 'Smoking', 3)",
        )
        connection.execSQL(
            "INSERT INTO habit_event_records " +
                "(id, habitId, startTime, endTime, eventCount, comment) " +
                "VALUES ('$LegacyRecordId', '$LegacyHabitId', 100, 200, 1, 'note')",
        )
        connection.execSQL(
            "INSERT INTO habits_widgets (id, systemId, habitIds) " +
                "VALUES (7, 42, '$LegacyHabitId')",
        )
        connection.execSQL(
            "INSERT INTO app_settings (id, habitOrder, habitsWithNotificationsEnabled) " +
                "VALUES (0, '', '')",
        )
        connection.execSQL("PRAGMA user_version = 5")
    }
}

private const val CreateHabitsTableV5 = "CREATE TABLE IF NOT EXISTS `habits` " +
    "(`id` TEXT NOT NULL, `name` TEXT NOT NULL, `iconId` INTEGER NOT NULL, PRIMARY KEY(`id`))"

private const val CreateHabitEventRecordsTableV5 =
    "CREATE TABLE IF NOT EXISTS `habit_event_records` " +
        "(`id` TEXT NOT NULL, `habitId` TEXT NOT NULL, `startTime` INTEGER NOT NULL, " +
        "`endTime` INTEGER NOT NULL, `eventCount` INTEGER NOT NULL, `comment` TEXT NOT NULL, " +
        "PRIMARY KEY(`id`), FOREIGN KEY(`habitId`) REFERENCES `habits`(`id`) " +
        "ON UPDATE NO ACTION ON DELETE CASCADE )"

private const val CreateHabitEventRecordsIndexV5 =
    "CREATE INDEX IF NOT EXISTS `index_habit_event_records_habitId_endTime` " +
        "ON `habit_event_records` (`habitId`, `endTime`)"

private const val CreatePremiumStatusTableV5 = "CREATE TABLE IF NOT EXISTS `premium_status` " +
    "(`expiresAt` INTEGER NOT NULL, `id` INTEGER NOT NULL, PRIMARY KEY(`id`))"

private const val CreateOfferInfoTableV5 = "CREATE TABLE IF NOT EXISTS `offer_info` " +
    "(`id` TEXT NOT NULL, `dismissTime` INTEGER, PRIMARY KEY(`id`))"

private const val CreateHabitsWidgetsTableV5 = "CREATE TABLE IF NOT EXISTS `habits_widgets` " +
    "(`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `systemId` INTEGER NOT NULL, " +
    "`habitIds` TEXT NOT NULL)"

private const val CreateHabitsWidgetsIndexV5 =
    "CREATE UNIQUE INDEX IF NOT EXISTS `index_habits_widgets_systemId` " +
        "ON `habits_widgets` (`systemId`)"

private const val CreateAppSettingsTableV5 = "CREATE TABLE IF NOT EXISTS `app_settings` " +
    "(`id` INTEGER NOT NULL, `habitOrder` TEXT NOT NULL, " +
    "`habitsWithNotificationsEnabled` TEXT NOT NULL DEFAULT '', PRIMARY KEY(`id`))"
