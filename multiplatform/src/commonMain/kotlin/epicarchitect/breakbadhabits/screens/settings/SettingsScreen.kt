package epicarchitect.breakbadhabits.screens.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import epicarchitect.breakbadhabits.database.clearAllUserDataPreservingPremium
import epicarchitect.breakbadhabits.export.BackupCache
import epicarchitect.breakbadhabits.export.BackupFailure
import epicarchitect.breakbadhabits.export.BackupImportLauncher
import epicarchitect.breakbadhabits.export.BackupResult
import epicarchitect.breakbadhabits.export.BackupTooLargeException
import epicarchitect.breakbadhabits.export.backupExportDateText
import epicarchitect.breakbadhabits.export.exportBackup
import epicarchitect.breakbadhabits.export.rememberBackupImportLauncher
import epicarchitect.breakbadhabits.export.restoreBackup
import epicarchitect.breakbadhabits.infrastructure.AppDatabase
import epicarchitect.breakbadhabits.infrastructure.analyticsOperator
import epicarchitect.breakbadhabits.resources.Res
import epicarchitect.breakbadhabits.resources.cancel
import epicarchitect.breakbadhabits.resources.common_delete
import epicarchitect.breakbadhabits.resources.common_ok
import epicarchitect.breakbadhabits.resources.settings_backup_create
import epicarchitect.breakbadhabits.resources.settings_backup_create_error
import epicarchitect.breakbadhabits.resources.settings_backup_invalid_file
import epicarchitect.breakbadhabits.resources.settings_backup_newer_version
import epicarchitect.breakbadhabits.resources.settings_backup_replace
import epicarchitect.breakbadhabits.resources.settings_backup_replace_description
import epicarchitect.breakbadhabits.resources.settings_backup_restore_dialog_title
import epicarchitect.breakbadhabits.resources.settings_backup_restore_error
import epicarchitect.breakbadhabits.resources.settings_backup_restore_exported_at
import epicarchitect.breakbadhabits.resources.settings_backup_restore_file
import epicarchitect.breakbadhabits.resources.settings_backup_restore_result_title
import epicarchitect.breakbadhabits.resources.settings_backup_restore_unknown_date
import epicarchitect.breakbadhabits.resources.settings_backup_restored
import epicarchitect.breakbadhabits.resources.settings_backup_restoring
import epicarchitect.breakbadhabits.resources.settings_backup_too_large_error
import epicarchitect.breakbadhabits.resources.settings_delete_data_dialog_message
import epicarchitect.breakbadhabits.resources.settings_delete_data_dialog_title
import epicarchitect.breakbadhabits.uikit.AsyncAction
import epicarchitect.breakbadhabits.uikit.Dialog
import epicarchitect.breakbadhabits.uikit.PrimaryButton
import epicarchitect.breakbadhabits.uikit.SecondaryButton
import epicarchitect.breakbadhabits.uikit.rememberAsyncAction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Clock

@Composable
fun SettingsScreen(modifier: Modifier = Modifier) {
    val state = remember { SettingsScreenState() }
    val actions = rememberSettingsActions(state)

    SettingsDialogs(
        state = state,
        actions = actions,
    )

    SettingsContent(
        state = state,
        actions = actions,
        modifier = modifier,
    )
}

internal class SettingsScreenState {
    var showDeleteDataDialog by mutableStateOf(false)
        private set
    var pendingBackup by mutableStateOf(BackupCache.pending)
        private set
    var restoreResult by mutableStateOf<BackupResult?>(null)
        private set
    var showBackupErrorDialog by mutableStateOf(false)
        private set
    var backupExportTooLarge by mutableStateOf(false)
        private set

    fun requestDeleteAllData() {
        showDeleteDataDialog = true
    }

    fun dismissDeleteAllData() {
        showDeleteDataDialog = false
    }

    fun clearPendingBackup() {
        BackupCache.pending = null
        pendingBackup = null
    }

    fun showRestoreResult(result: BackupResult) {
        restoreResult = result
    }

    fun dismissRestoreResult() {
        restoreResult = null
    }

    fun onExportError(tooLarge: Boolean) {
        backupExportTooLarge = tooLarge
        showBackupErrorDialog = true
    }

    fun dismissBackupError() {
        showBackupErrorDialog = false
        backupExportTooLarge = false
    }

    fun onImportResult(result: BackupResult) {
        when (result) {
            is BackupResult.Ready -> {
                BackupCache.pending = result
                pendingBackup = result
            }

            is BackupResult.Failed -> {
                BackupCache.pending = null
                pendingBackup = null
                restoreResult = result
            }

            BackupResult.Restored -> Unit
        }
    }
}

internal class SettingsScreenActions(
    val deleteAllDataAction: AsyncAction,
    val exportAction: AsyncAction,
    val restoreAction: AsyncAction,
    val backupImportLauncher: BackupImportLauncher,
)

@Composable
private fun rememberSettingsActions(state: SettingsScreenState): SettingsScreenActions {
    val deleteAllDataAction = rememberAsyncAction {
        val now = Clock.System.now()
        withContext(Dispatchers.Default) {
            AppDatabase.clearAllUserDataPreservingPremium(now)
        }
        analyticsOperator.setEnabled(false)
        state.dismissDeleteAllData()
    }
    val exportAction = rememberAsyncAction(
        onError = { throwable ->
            analyticsOperator.logError(throwable)
            state.onExportError(throwable is BackupTooLargeException)
        },
    ) {
        exportBackup()
    }
    val restoreAction = rememberAsyncAction(
        onError = { throwable ->
            analyticsOperator.logError(throwable)
            state.clearPendingBackup()
            state.showRestoreResult(BackupResult.Failed(BackupFailure.Error))
        },
    ) {
        state.pendingBackup?.let { pending ->
            val result = restoreBackup(pending.backup)
            state.clearPendingBackup()
            state.showRestoreResult(result)
        }
    }
    val backupImportLauncher = rememberBackupImportLauncher(state::onImportResult)
    return remember(
        deleteAllDataAction,
        exportAction,
        restoreAction,
        backupImportLauncher,
    ) {
        SettingsScreenActions(
            deleteAllDataAction = deleteAllDataAction,
            exportAction = exportAction,
            restoreAction = restoreAction,
            backupImportLauncher = backupImportLauncher,
        )
    }
}

@Composable
private fun SettingsDialogs(
    state: SettingsScreenState,
    actions: SettingsScreenActions,
) {
    if (state.showDeleteDataDialog) {
        DeleteAllDataDialog(
            deleting = actions.deleteAllDataAction.isRunning,
            onDismiss = {
                if (!actions.deleteAllDataAction.isRunning) state.dismissDeleteAllData()
            },
            onConfirm = actions.deleteAllDataAction::invoke,
        )
    }

    state.pendingBackup?.let { pending ->
        RestoreBackupDialog(
            fileName = pending.fileName,
            exportedAt = pending.backup.exportedAt,
            timeZone = pending.backup.timeZone,
            isRestoring = actions.restoreAction.isRunning,
            onRestore = actions.restoreAction::invoke,
            onDismiss = {
                if (!actions.restoreAction.isRunning) state.clearPendingBackup()
            },
        )
    }

    state.restoreResult?.let { result ->
        RestoreResultDialog(
            result = result,
            onDismiss = state::dismissRestoreResult,
        )
    }

    if (state.showBackupErrorDialog) {
        SettingsBackupErrorDialog(
            tooLarge = state.backupExportTooLarge,
            onDismiss = state::dismissBackupError,
        )
    }
}

@Composable
internal fun SettingsBackupErrorDialog(
    tooLarge: Boolean,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(text = stringResource(Res.string.settings_backup_create))
        },
        text = {
            Text(
                text = stringResource(
                    if (tooLarge) {
                        Res.string.settings_backup_too_large_error
                    } else {
                        Res.string.settings_backup_create_error
                    },
                ),
            )
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(Res.string.common_ok))
            }
        },
    )
}

@Composable
internal fun RestoreBackupDialog(
    fileName: String,
    exportedAt: Long,
    timeZone: String,
    isRestoring: Boolean,
    onRestore: () -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(onDismiss = { if (!isRestoring) onDismiss() }) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
        ) {
            RestoreBackupSummary(
                fileName = fileName,
                exportedAt = exportedAt,
                timeZone = timeZone,
            )

            Spacer(Modifier.height(20.dp))

            RestoreBackupActions(
                isRestoring = isRestoring,
                onRestore = onRestore,
                onDismiss = onDismiss,
            )
        }
    }
}

@Composable
private fun RestoreBackupSummary(
    fileName: String,
    exportedAt: Long,
    timeZone: String,
) {
    Column {
        Text(
            text = stringResource(Res.string.settings_backup_restore_dialog_title),
            style = MaterialTheme.typography.titleMedium,
        )

        Spacer(Modifier.height(8.dp))

        Text(
            text = stringResource(
                Res.string.settings_backup_restore_file,
                fileName.ifBlank { "—" },
            ),
            style = MaterialTheme.typography.bodyMedium,
        )

        Spacer(Modifier.height(4.dp))

        Text(
            text = stringResource(
                Res.string.settings_backup_restore_exported_at,
                backupExportDateText(exportedAt, timeZone)
                    ?: stringResource(Res.string.settings_backup_restore_unknown_date),
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Spacer(Modifier.height(12.dp))

        Text(
            text = stringResource(Res.string.settings_backup_replace_description),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
        )
    }
}

@Composable
private fun RestoreBackupActions(
    isRestoring: Boolean,
    onRestore: () -> Unit,
    onDismiss: () -> Unit,
) {
    if (isRestoring) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            CircularProgressIndicator()
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(Res.string.settings_backup_restoring),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    } else {
        Column(modifier = Modifier.fillMaxWidth()) {
            PrimaryButton(
                modifier = Modifier.fillMaxWidth(),
                text = stringResource(Res.string.settings_backup_replace),
                onClick = onRestore,
            )

            Spacer(Modifier.height(8.dp))

            SecondaryButton(
                modifier = Modifier.fillMaxWidth(),
                text = stringResource(Res.string.cancel),
                onClick = onDismiss,
            )
        }
    }
}

@Composable
internal fun RestoreResultDialog(
    result: BackupResult,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(text = stringResource(Res.string.settings_backup_restore_result_title))
        },
        text = {
            Text(
                text = when (result) {
                    BackupResult.Restored ->
                        stringResource(Res.string.settings_backup_restored)

                    is BackupResult.Failed -> when (result.failure) {
                        BackupFailure.InvalidFile ->
                            stringResource(Res.string.settings_backup_invalid_file)

                        BackupFailure.NewerVersion ->
                            stringResource(Res.string.settings_backup_newer_version)

                        BackupFailure.Error ->
                            stringResource(Res.string.settings_backup_restore_error)
                    }

                    is BackupResult.Ready ->
                        stringResource(Res.string.settings_backup_restore_error)
                },
            )
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(Res.string.common_ok))
            }
        },
    )
}

@Composable
internal fun DeleteAllDataDialog(
    deleting: Boolean,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(text = stringResource(Res.string.settings_delete_data_dialog_title))
        },
        text = {
            Text(text = stringResource(Res.string.settings_delete_data_dialog_message))
        },
        confirmButton = {
            TextButton(
                enabled = !deleting,
                onClick = onConfirm,
            ) {
                Text(
                    text = stringResource(Res.string.common_delete),
                    color = MaterialTheme.colorScheme.error,
                )
            }
        },
        dismissButton = {
            TextButton(
                enabled = !deleting,
                onClick = onDismiss,
            ) {
                Text(text = stringResource(Res.string.cancel))
            }
        },
    )
}
