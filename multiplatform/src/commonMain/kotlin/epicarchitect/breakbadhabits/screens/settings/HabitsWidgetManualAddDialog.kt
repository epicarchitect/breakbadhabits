package epicarchitect.breakbadhabits.screens.settings

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import epicarchitect.breakbadhabits.resources.Res
import epicarchitect.breakbadhabits.resources.habits_widget_add_error_close
import epicarchitect.breakbadhabits.resources.habits_widget_add_error_message
import epicarchitect.breakbadhabits.resources.habits_widget_manual_add_title
import epicarchitect.breakbadhabits.uikit.PreviewTheme
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun HabitsWidgetManualAddDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(text = stringResource(Res.string.habits_widget_manual_add_title))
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

@Preview(locale = "en")
@Preview(locale = "ru")
@Preview(locale = "ru", fontScale = 2f)
@Composable
private fun HabitsWidgetManualAddDialogPreview() {
    PreviewTheme {
        HabitsWidgetManualAddDialog(onDismiss = {})
    }
}
