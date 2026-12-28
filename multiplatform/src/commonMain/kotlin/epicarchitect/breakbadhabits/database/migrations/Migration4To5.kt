package epicarchitect.breakbadhabits.database.migrations

import androidx.room3.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

class Migration4To5 : Migration(startVersion = 4, endVersion = 5) {
    override suspend fun migrate(connection: SQLiteConnection) {
        connection.execSQL("ALTER TABLE `habit_widgets` RENAME TO `habits_widgets`")
        connection.execSQL("DROP INDEX `index_habit_widgets_systemId`")
        connection.execSQL(
            "CREATE UNIQUE INDEX IF NOT EXISTS `index_habits_widgets_systemId` " +
                "ON `habits_widgets` (`systemId`)",
        )
    }
}
