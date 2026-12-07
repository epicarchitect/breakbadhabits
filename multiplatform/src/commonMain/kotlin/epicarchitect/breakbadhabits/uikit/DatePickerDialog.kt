package epicarchitect.breakbadhabits.uikit

import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import epicarchitect.breakbadhabits.resources.Res
import epicarchitect.breakbadhabits.resources.cancel
import epicarchitect.breakbadhabits.resources.common_ok
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.UtcOffset
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Clock
import kotlin.time.Instant
import androidx.compose.material3.DatePickerDialog as MaterialDatePickerDialog

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DatePickerDialog(
    selectedDate: LocalDate?,
    onDismiss: () -> Unit,
    onConfirm: (LocalDate) -> Unit,
    isSelectableDate: (LocalDate) -> Boolean,
    timeZone: TimeZone,
    modifier: Modifier = Modifier,
) {
    val currentDate = remember { Clock.System.now().toLocalDateTime(timeZone).date }
    val datePickerState = rememberDatePickerState(
        initialSelectedDateMillis = (selectedDate ?: currentDate).toUtcEpochMillis(),
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long): Boolean =
                isSelectableDate(utcDateFromEpochMillis(utcTimeMillis))
        },
    )

    MaterialDatePickerDialog(
        modifier = modifier,
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                enabled = datePickerState.selectedDateMillis != null,
                onClick = {
                    datePickerState.selectedDateMillis?.let {
                        onConfirm(utcDateFromEpochMillis(it))
                    }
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
    ) {
        DatePicker(state = datePickerState)
    }
}

private fun LocalDate.toUtcEpochMillis() = LocalDateTime(
    date = this,
    time = LocalTime(hour = 0, minute = 0),
).toInstant(UtcOffset.ZERO).toEpochMilliseconds()

private fun utcDateFromEpochMillis(epochMilliseconds: Long) =
    Instant.fromEpochMilliseconds(epochMilliseconds).toLocalDateTime(TimeZone.UTC).date

@Preview(widthDp = 360, heightDp = 600, name = "DatePickerDialog")
@Composable
private fun DatePickerDialogPreview() {
    PreviewTheme {
        DatePickerDialog(
            selectedDate = null,
            onDismiss = {},
            onConfirm = {},
            isSelectableDate = { true },
            timeZone = TimeZone.currentSystemDefault(),
            modifier = Modifier,
        )
    }
}
