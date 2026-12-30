package epicarchitect.breakbadhabits.database

import android.content.Context
import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import epicarchitect.breakbadhabits.database.migrations.Migration1To2
import epicarchitect.breakbadhabits.database.migrations.Migration2To3
import epicarchitect.breakbadhabits.database.migrations.Migration3To4
import epicarchitect.breakbadhabits.database.migrations.Migration4To5
import epicarchitect.breakbadhabits.database.migrations.Migration5To6
import kotlinx.coroutines.Dispatchers

class AndroidAppDatabaseFactory(private val context: Context) : AppDatabaseFactory {
    override fun create(databaseName: String) =
        Room.databaseBuilder<AppDatabase>(context = context, name = databaseName)
            .setDriver(BundledSQLiteDriver())
            .setQueryCoroutineContext(Dispatchers.IO)
            .addMigrations(
                Migration1To2(),
                Migration2To3(),
                Migration3To4(),
                Migration4To5(),
                Migration5To6(),
            )
            .addCallback(DefaultAppSettingsCallback())
            .build()
}
