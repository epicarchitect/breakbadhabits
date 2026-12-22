package epicarchitect.breakbadhabits.uikit

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Today
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.tooling.preview.Preview
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.TimeZoneContext

@Composable
fun DateInputChip(
    selectedDate: LocalDate?,
    label: () -> String,
    icon: ImageVector,
    maxDate: LocalDate?,
    timeZone: TimeZone,
    onValueChange: (LocalDate) -> Unit,
    onClearClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    var showPicker by remember { mutableStateOf(false) }

    if (showPicker) {
        DatePickerDialog(
            selectedDate = selectedDate,
            onDismiss = { showPicker = false },
            onConfirm = {
                onValueChange(it)
                showPicker = false
            },
            isSelectableDate = { date -> maxDate == null || date <= maxDate },
            timeZone = timeZone,
        )
    }

    SelectionInputChip(
        selected = selectedDate != null,
        label = label,
        icon = icon,
        onClearClick = onClearClick,
        onClick = { showPicker = true },
        modifier = modifier,
    )
}

@Preview
@Composable
private fun DateInputChipPreview() {
    PreviewTheme {
        DateInputChip(
            selectedDate = LocalDate(year = 2026, month = 11, day = 28),
            label = { "28 ноября 2026" },
            icon = Icons.Filled.Today,
            maxDate = LocalDate(year = 2026, month = 11, day = 28),
            timeZone = TimeZoneContext.System.currentTimeZone(),
            onValueChange = {},
            onClearClick = {},
            modifier = Modifier,
        )
    }
}

@Preview
@Composable
private fun DateInputChipUnselectedPreview() {
    PreviewTheme {
        DateInputChip(
            selectedDate = null,
            label = { "Выбрать дату" },
            icon = Icons.Filled.Today,
            maxDate = null,
            timeZone = TimeZoneContext.System.currentTimeZone(),
            onValueChange = {},
            onClearClick = null,
            modifier = Modifier,
        )
    }
}
