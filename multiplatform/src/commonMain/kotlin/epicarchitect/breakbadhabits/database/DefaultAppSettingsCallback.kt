package epicarchitect.breakbadhabits.database

import androidx.room3.RoomDatabase
import androidx.sqlite.SQLiteConnection

class DefaultAppSettingsCallback : RoomDatabase.Callback() {
    override suspend fun onOpen(connection: SQLiteConnection) {
        connection.prepare(
            "INSERT OR IGNORE INTO `app_settings` (`id`, `habitOrder`) VALUES (0, '[]')",
        ).use { statement ->
            statement.step()
        }
    }
}
