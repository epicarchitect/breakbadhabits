package epicarchitect.breakbadhabits.screens.habits.widgets.creation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import epicarchitect.breakbadhabits.resources.Res
import epicarchitect.breakbadhabits.resources.habit_widget_add_error_close
import epicarchitect.breakbadhabits.resources.habit_widget_add_error_details
import epicarchitect.breakbadhabits.resources.habit_widget_add_error_message
import epicarchitect.breakbadhabits.resources.habit_widget_add_error_title
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun HabitWidgetAddErrorDialog(
    error: Throwable,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(text = stringResource(Res.string.habit_widget_add_error_title))
        },
        text = {
            Column {
                Text(text = stringResource(Res.string.habit_widget_add_error_message))
                val details = error.message
                if (details != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = stringResource(
                            Res.string.habit_widget_add_error_details,
                            details,
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(Res.string.habit_widget_add_error_close))
            }
        },
    )
}
