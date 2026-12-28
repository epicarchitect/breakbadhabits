package epicarchitect.breakbadhabits.database.migrations

import androidx.room3.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

class Migration3To4 : Migration(startVersion = 3, endVersion = 4) {
    override suspend fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            "ALTER TABLE `app_settings` " +
                "ADD COLUMN `habitsWithNotificationsEnabled` TEXT NOT NULL DEFAULT ''",
        )
    }
}
