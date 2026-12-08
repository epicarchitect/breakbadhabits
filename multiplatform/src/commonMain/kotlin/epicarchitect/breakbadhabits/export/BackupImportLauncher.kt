package epicarchitect.breakbadhabits.export

import androidx.compose.runtime.Composable

internal fun interface BackupImportLauncher {
    fun launch()
}

@Composable
internal expect fun rememberBackupImportLauncher(onResult: (BackupResult) -> Unit): BackupImportLauncher
