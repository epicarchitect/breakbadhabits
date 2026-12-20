@file:Suppress("MagicNumber")

package epicarchitect.breakbadhabits.uikit

import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import epicarchitect.breakbadhabits.format.is24HourFormat
import epicarchitect.breakbadhabits.resources.Res
import epicarchitect.breakbadhabits.resources.cancel
import epicarchitect.breakbadhabits.resources.common_ok
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZoneContext
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Clock
import androidx.compose.material3.TimePickerDialog as MaterialTimePickerDialog

@Composable
fun TimePickerDialog(
    initialTime: LocalTime?,
    onDismiss: () -> Unit,
    onConfirm: (LocalTime) -> Unit,
    modifier: Modifier = Modifier,
) {
    val currentTime = remember {
        Clock.System.now().toLocalDateTime(TimeZoneContext.System.currentTimeZone()).time
    }
    val timePickerState = rememberTimePickerState(
        initialHour = initialTime?.hour ?: currentTime.hour,
        initialMinute = initialTime?.minute ?: currentTime.minute,
        is24Hour = is24HourFormat(),
    )

    MaterialTimePickerDialog(
        modifier = modifier,
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    onConfirm(
                        LocalTime(
                            hour = timePickerState.hour,
                            minute = timePickerState.minute,
                        ),
                    )
                },
            ) {
                Text(text = stringResource(Res.string.common_ok))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                colors = ButtonDefaults.textButtonColors(
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
            ) {
                Text(text = stringResource(Res.string.cancel))
            }
        },
        title = {},
    ) {
        TimePicker(state = timePickerState)
    }
}

@Preview(locale = "en")
@Preview(locale = "ru")
@Composable
private fun TimePickerDialogPreview() {
    PreviewTheme {
        TimePickerDialog(
            initialTime = LocalTime(hour = 16, minute = 16),
            onDismiss = {},
            onConfirm = {},
            modifier = Modifier,
        )
    }
}
