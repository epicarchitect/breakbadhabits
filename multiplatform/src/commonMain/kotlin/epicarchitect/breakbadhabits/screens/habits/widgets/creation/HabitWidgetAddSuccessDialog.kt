package epicarchitect.breakbadhabits.screens.habits.widgets.creation

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import epicarchitect.breakbadhabits.resources.Res
import epicarchitect.breakbadhabits.resources.habit_widget_added_done
import epicarchitect.breakbadhabits.resources.habit_widget_added_message
import epicarchitect.breakbadhabits.resources.habit_widget_added_title
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun HabitWidgetAddSuccessDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(text = stringResource(Res.string.habit_widget_added_title))
        },
        text = {
            Text(text = stringResource(Res.string.habit_widget_added_message))
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(Res.string.habit_widget_added_done))
            }
        },
    )
}
