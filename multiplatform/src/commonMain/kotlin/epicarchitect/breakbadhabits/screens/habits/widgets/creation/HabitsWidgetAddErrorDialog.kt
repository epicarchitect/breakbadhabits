package epicarchitect.breakbadhabits.screens.habits.widgets.creation

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import epicarchitect.breakbadhabits.resources.Res
import epicarchitect.breakbadhabits.resources.habits_widget_add_error_close
import epicarchitect.breakbadhabits.resources.habits_widget_add_error_message
import epicarchitect.breakbadhabits.resources.habits_widget_add_error_title
import epicarchitect.breakbadhabits.resources.habits_widget_save_error_message
import epicarchitect.breakbadhabits.resources.habits_widget_save_error_retry
import epicarchitect.breakbadhabits.resources.habits_widget_save_error_title
import epicarchitect.breakbadhabits.uikit.PreviewTheme
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun HabitsWidgetAddErrorDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(text = stringResource(Res.string.habits_widget_add_error_title))
        },
        text = {
            Text(text = stringResource(Res.string.habits_widget_add_error_message))
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(Res.string.habits_widget_add_error_close))
            }
        },
    )
}

@Composable
internal fun HabitsWidgetSaveErrorDialog(
    onDismiss: () -> Unit,
    onRetry: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(text = stringResource(Res.string.habits_widget_save_error_title))
        },
        text = {
            Text(text = stringResource(Res.string.habits_widget_save_error_message))
        },
        confirmButton = {
            TextButton(onClick = onRetry) {
                Text(text = stringResource(Res.string.habits_widget_save_error_retry))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(Res.string.habits_widget_add_error_close))
            }
        },
    )
}

@Preview(locale = "en")
@Preview(locale = "ru")
@Preview(locale = "ru", fontScale = 2f)
@Composable
private fun HabitsWidgetAddErrorDialogPreview() {
    PreviewTheme {
        HabitsWidgetAddErrorDialog(onDismiss = {})
    }
}

@Preview(locale = "en")
@Preview(locale = "ru")
@Preview(locale = "ru", fontScale = 2f)
@Composable
private fun HabitsWidgetSaveErrorDialogPreview() {
    PreviewTheme {
        HabitsWidgetSaveErrorDialog(
            onDismiss = {},
            onRetry = {},
        )
    }
}
