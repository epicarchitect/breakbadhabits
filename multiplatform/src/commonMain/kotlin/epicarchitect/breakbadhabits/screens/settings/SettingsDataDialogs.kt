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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import epicarchitect.breakbadhabits.export.BackupFailure
import epicarchitect.breakbadhabits.export.BackupResult
import epicarchitect.breakbadhabits.export.backupExportDateText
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
import epicarchitect.breakbadhabits.uikit.PreviewTheme
import epicarchitect.breakbadhabits.uikit.PrimaryButton
import epicarchitect.breakbadhabits.uikit.SecondaryButton
import org.jetbrains.compose.resources.stringResource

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
    restoreAction: AsyncAction,
    onDismiss: () -> Unit,
) {
    Dialog(onDismiss = { if (!restoreAction.isRunning) onDismiss() }) {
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
                restoreAction = restoreAction,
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
                backupExportDateText(exportedAt = exportedAt, timeZoneId = timeZone)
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
    restoreAction: AsyncAction,
    onDismiss: () -> Unit,
) {
    if (restoreAction.isRunning) {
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
                onClick = restoreAction::invoke,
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

@Preview(locale = "en")
@Preview(locale = "ru")
@Composable
private fun DeleteAllDataDialogPreview() {
    PreviewTheme {
        DeleteAllDataDialog(
            deleting = false,
            onDismiss = {},
            onConfirm = {},
        )
    }
}

@Preview(locale = "en")
@Preview(locale = "ru")
@Composable
private fun RestoreBackupDialogPreview() {
    PreviewTheme {
        RestoreBackupDialog(
            fileName = "breakbadhabits-backup-2026-11-26.json",
            exportedAt = 1764150000,
            timeZone = "Europe/Moscow",
            restoreAction = object : AsyncAction {
                override val isRunning = false
                override fun invoke() = Unit
            },
            onDismiss = {},
        )
    }
}

@Preview(locale = "en")
@Preview(locale = "ru")
@Composable
private fun RestoreResultDialogPreview() {
    PreviewTheme {
        RestoreResultDialog(
            result = BackupResult.Restored,
            onDismiss = {},
        )
    }
}
