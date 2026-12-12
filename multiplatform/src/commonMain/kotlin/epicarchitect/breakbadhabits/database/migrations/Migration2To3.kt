package epicarchitect.breakbadhabits.database.migrations

import androidx.room3.migration.Migration
import androidx.sqlite.SQLiteConnection

val MIGRATION_2_3 = object : Migration(startVersion = 2, endVersion = 3) {
    override suspend fun migrate(connection: SQLiteConnection) {
        connection.exec(
            "CREATE TABLE IF NOT EXISTS `offer_info` (" +
                "`id` TEXT NOT NULL, " +
                "`dismissTime` INTEGER, " +
                "PRIMARY KEY(`id`))",
        )
        connection.exec(
            "INSERT INTO `offer_info` (`id`, `dismissTime`) " +
                "SELECT `id`, `dismissTime` FROM `premium_offer_info`",
        )
        connection.exec("DROP TABLE `premium_offer_info`")
    }
}

private fun SQLiteConnection.exec(sql: String) {
    prepare(sql).use { statement ->
        statement.step()
    }
}
