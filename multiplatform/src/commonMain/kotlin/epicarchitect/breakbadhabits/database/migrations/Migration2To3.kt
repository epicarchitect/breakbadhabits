package epicarchitect.breakbadhabits.database.migrations

import androidx.room3.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

class Migration2To3 : Migration(startVersion = 2, endVersion = 3) {
    override suspend fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            "CREATE TABLE IF NOT EXISTS `offer_info` (" +
                "`id` TEXT NOT NULL, " +
                "`dismissTime` INTEGER, " +
                "PRIMARY KEY(`id`))",
        )
        connection.execSQL(
            "INSERT INTO `offer_info` (`id`, `dismissTime`) " +
                "SELECT `id`, `dismissTime` FROM `premium_offer_info`",
        )
        connection.execSQL("DROP TABLE `premium_offer_info`")
    }
}
