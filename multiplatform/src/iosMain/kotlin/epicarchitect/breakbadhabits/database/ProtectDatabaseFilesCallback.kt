package epicarchitect.breakbadhabits.database

import androidx.room3.RoomDatabase
import androidx.sqlite.SQLiteConnection
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSFileManager
import platform.Foundation.NSFileProtectionComplete
import platform.Foundation.NSFileProtectionKey

@OptIn(ExperimentalForeignApi::class)
internal class ProtectDatabaseFilesCallback(
    private val databaseFilePath: String,
) : RoomDatabase.Callback() {
    override suspend fun onOpen(connection: SQLiteConnection) {
        val fileManager = NSFileManager.defaultManager
        listOf(
            databaseFilePath,
            "$databaseFilePath-wal",
            "$databaseFilePath-shm",
        ).forEach { path ->
            if (fileManager.fileExistsAtPath(path)) {
                check(
                    fileManager.setAttributes(
                        attributes = mapOf(
                            NSFileProtectionKey to NSFileProtectionComplete,
                        ),
                        ofItemAtPath = path,
                        error = null,
                    ),
                ) {
                    "Failed to protect database file $path"
                }
            }
        }
    }
}
