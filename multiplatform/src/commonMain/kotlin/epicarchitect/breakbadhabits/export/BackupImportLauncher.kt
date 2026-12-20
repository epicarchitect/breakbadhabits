package epicarchitect.breakbadhabits.export

import androidx.compose.runtime.Composable

@Composable
internal expect fun rememberBackupImportLauncher(onResult: (BackupResult) -> Unit): () -> Unit
