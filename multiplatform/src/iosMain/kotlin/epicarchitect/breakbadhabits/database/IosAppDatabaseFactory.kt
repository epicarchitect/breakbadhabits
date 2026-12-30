package epicarchitect.breakbadhabits.database

import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import epicarchitect.breakbadhabits.database.migrations.Migration1To2
import epicarchitect.breakbadhabits.database.migrations.Migration2To3
import epicarchitect.breakbadhabits.database.migrations.Migration3To4
import epicarchitect.breakbadhabits.database.migrations.Migration4To5
import epicarchitect.breakbadhabits.database.migrations.Migration5To6
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import platform.Foundation.NSApplicationSupportDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSSearchPathForDirectoriesInDomains
import platform.Foundation.NSURL
import platform.Foundation.NSURLIsExcludedFromBackupKey
import platform.Foundation.NSUserDomainMask

class IosAppDatabaseFactory : AppDatabaseFactory {

    @OptIn(ExperimentalForeignApi::class)
    override fun create(databaseName: String): AppDatabase {
        val applicationSupportDirectory = NSSearchPathForDirectoriesInDomains(
            directory = NSApplicationSupportDirectory,
            domainMask = NSUserDomainMask,
            expandTilde = true,
        ).first() as String
        val databasesDirectory = "$applicationSupportDirectory/databases"

        check(
            NSFileManager.defaultManager.createDirectoryAtPath(
                path = databasesDirectory,
                withIntermediateDirectories = true,
                attributes = null,
                error = null,
            ),
        ) {
            "Failed to create databases directory"
        }

        check(
            NSURL.fileURLWithPath(databasesDirectory).setResourceValue(
                value = true,
                forKey = NSURLIsExcludedFromBackupKey,
                error = null,
            ),
        ) {
            "Failed to exclude databases directory from backup"
        }

        val databaseFilePath = "$databasesDirectory/$databaseName"

        return Room.databaseBuilder<AppDatabase>(databaseFilePath)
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
            .addCallback(ProtectDatabaseFilesCallback(databaseFilePath))
            .build()
    }
}
