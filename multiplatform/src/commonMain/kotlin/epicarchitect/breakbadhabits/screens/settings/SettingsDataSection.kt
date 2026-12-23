package epicarchitect.breakbadhabits.screens.settings

import androidx.compose.foundation.clickable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.room3.withWriteTransaction
import epicarchitect.breakbadhabits.database.AppSettings
import epicarchitect.breakbadhabits.export.BackupCache
import epicarchitect.breakbadhabits.export.BackupFailure
import epicarchitect.breakbadhabits.export.BackupResult
import epicarchitect.breakbadhabits.export.BackupTooLargeException
import epicarchitect.breakbadhabits.export.exportBackup
import epicarchitect.breakbadhabits.export.rememberBackupImportLauncher
import epicarchitect.breakbadhabits.export.restoreBackup
import epicarchitect.breakbadhabits.infrastructure.AnalyticsOperator
import epicarchitect.breakbadhabits.infrastructure.AppDatabase
import epicarchitect.breakbadhabits.resources.Res
import epicarchitect.breakbadhabits.resources.settings_backup_create
import epicarchitect.breakbadhabits.resources.settings_backup_restore
import epicarchitect.breakbadhabits.resources.settings_data_title
import epicarchitect.breakbadhabits.resources.settings_delete_all_data
import epicarchitect.breakbadhabits.uikit.AdaptiveContent
import epicarchitect.breakbadhabits.uikit.AsyncAction
import epicarchitect.breakbadhabits.uikit.PreviewTheme
import epicarchitect.breakbadhabits.uikit.rememberAsyncAction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Clock
import kotlin.time.Instant
import epicarchitect.breakbadhabits.database.AppDatabase as AppDatabaseType

@Composable
internal fun SettingsDataSection() {
    var pendingBackup by remember { mutableStateOf(BackupCache.pending) }
    var restoreResult by remember { mutableStateOf<BackupResult?>(null) }
    var showBackupErrorDialog by remember { mutableStateOf(false) }
    var backupExportTooLarge by remember { mutableStateOf(false) }
    val backupImportLauncher = rememberBackupImportLauncher { result ->
        BackupCache.pending = result as? BackupResult.Ready
        pendingBackup = result as? BackupResult.Ready
        if (result is BackupResult.Failed) restoreResult = result
    }
    val exportAction = rememberAsyncAction(
        onError = { throwable ->
            AnalyticsOperator.logError(throwable)
            backupExportTooLarge = throwable is BackupTooLargeException
            showBackupErrorDialog = true
        },
    ) {
        exportBackup()
    }
    val restoreAction = rememberAsyncAction(
        onError = { throwable ->
            AnalyticsOperator.logError(throwable)
            BackupCache.pending = null
            pendingBackup = null
            restoreResult = BackupResult.Failed(BackupFailure.Error)
        },
    ) {
        pendingBackup?.let { pending ->
            restoreResult = restoreBackup(pending.backup)
            BackupCache.pending = null
            pendingBackup = null
        }
    }

    SettingsDataItems(
        onCreateBackup = exportAction::invoke,
        onRestoreBackup = backupImportLauncher,
    )

    SettingsDataDialogs(
        pendingBackup = pendingBackup,
        restoreResult = restoreResult,
        restoreAction = restoreAction,
        showBackupErrorDialog = showBackupErrorDialog,
        backupExportTooLarge = backupExportTooLarge,
        onDismissRestore = {
            BackupCache.pending = null
            pendingBackup = null
        },
        onDismissResult = { restoreResult = null },
        onDismissError = {
            showBackupErrorDialog = false
            backupExportTooLarge = false
        },
    )
}

@Composable
private fun SettingsDataItems(
    onCreateBackup: () -> Unit,
    onRestoreBackup: () -> Unit,
) {
    SettingsSection(title = stringResource(Res.string.settings_data_title)) {
        ListItem(
            modifier = Modifier.clickable { onCreateBackup() },
            leadingContent = {
                Icon(
                    imageVector = Icons.Filled.FileUpload,
                    contentDescription = null,
                )
            },
            content = {
                Text(text = stringResource(Res.string.settings_backup_create))
            },
        )
        SettingsDivider()
        ListItem(
            modifier = Modifier.clickable { onRestoreBackup() },
            leadingContent = {
                Icon(
                    imageVector = Icons.Filled.FileDownload,
                    contentDescription = null,
                )
            },
            content = {
                Text(text = stringResource(Res.string.settings_backup_restore))
            },
        )
        SettingsDivider()
        SettingsDeleteAllDataItem()
    }
}

private suspend fun AppDatabaseType.clearAllUserDataPreservingPremium(now: Instant) {
    val premiumStatus = premiumStatusDao.get()
        .first()
        ?.takeIf { it.expiresAt > now }
    withWriteTransaction {
        clearAllTables()
        premiumStatus?.let { premiumStatusDao.save(it) }
        appSettingsDao.save(
            AppSettings(
                id = 0,
                habitOrder = emptyList(),
                habitsWithNotificationsEnabled = emptyList(),
            ),
        )
    }
}

@Composable
private fun SettingsDeleteAllDataItem() {
    var showDeleteDataDialog by remember { mutableStateOf(false) }
    val deleteAllDataAction = rememberAsyncAction {
        withContext(Dispatchers.Default) {
            AppDatabase.clearAllUserDataPreservingPremium(Clock.System.now())
        }
        AnalyticsOperator.setEnabled(false)
        showDeleteDataDialog = false
    }

    ListItem(
        modifier = Modifier.clickable { showDeleteDataDialog = true },
        leadingContent = {
            Icon(
                imageVector = Icons.Filled.DeleteForever,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
            )
        },
        content = {
            Text(
                text = stringResource(Res.string.settings_delete_all_data),
                color = MaterialTheme.colorScheme.error,
            )
        },
    )

    if (showDeleteDataDialog) {
        DeleteAllDataDialog(
            deleting = deleteAllDataAction.isRunning,
            onDismiss = {
                if (!deleteAllDataAction.isRunning) showDeleteDataDialog = false
            },
            onConfirm = deleteAllDataAction::invoke,
        )
    }
}

@Composable
private fun SettingsDataDialogs(
    pendingBackup: BackupResult.Ready?,
    restoreResult: BackupResult?,
    restoreAction: AsyncAction,
    showBackupErrorDialog: Boolean,
    backupExportTooLarge: Boolean,
    onDismissRestore: () -> Unit,
    onDismissResult: () -> Unit,
    onDismissError: () -> Unit,
) {
    if (pendingBackup != null) {
        RestoreBackupDialog(
            fileName = pendingBackup.fileName,
            exportedAt = pendingBackup.backup.exportedAt,
            timeZone = pendingBackup.backup.timeZone,
            restoreAction = restoreAction,
            onDismiss = onDismissRestore,
        )
    } else if (restoreResult != null) {
        RestoreResultDialog(
            result = restoreResult,
            onDismiss = onDismissResult,
        )
    } else if (showBackupErrorDialog) {
        SettingsBackupErrorDialog(
            tooLarge = backupExportTooLarge,
            onDismiss = onDismissError,
        )
    }
}

@Preview(locale = "en")
@Preview(locale = "ru")
@Composable
private fun SettingsDataItemsPreview() {
    PreviewTheme {
        AdaptiveContent {
            SettingsDataItems(
                onCreateBackup = {},
                onRestoreBackup = {},
            )
        }
    }
}

@Preview(locale = "en")
@Preview(locale = "ru")
@Composable
private fun SettingsDeleteAllDataItemPreview() {
    PreviewTheme {
        SettingsDeleteAllDataItem()
    }
}
