package epicarchitect.breakbadhabits.uikit

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.tooling.preview.Preview
import kotlinx.datetime.LocalTime

@Composable
fun TimeInputChip(
    selectedTime: LocalTime?,
    label: () -> String,
    icon: ImageVector,
    onValueChange: (LocalTime) -> Unit,
    onClearClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    var showPicker by remember { mutableStateOf(false) }

    if (showPicker) {
        TimePickerDialog(
            initialTime = selectedTime,
            onDismiss = { showPicker = false },
            onConfirm = {
                onValueChange(it)
                showPicker = false
            },
        )
    }

    SelectionInputChip(
        selected = selectedTime != null,
        label = label,
        icon = icon,
        onClearClick = onClearClick,
        onClick = { showPicker = true },
        modifier = modifier,
    )
}

@Preview
@Composable
private fun TimeInputChipPreview() {
    PreviewTheme {
        TimeInputChip(
            selectedTime = LocalTime(hour = 16, minute = 16),
            label = { "16:16" },
            icon = Icons.Filled.AccessTime,
            onValueChange = {},
            onClearClick = {},
            modifier = Modifier,
        )
    }
}

@Preview
@Composable
private fun TimeInputChipUnselectedPreview() {
    PreviewTheme {
        TimeInputChip(
            selectedTime = null,
            label = { "Выбрать время" },
            icon = Icons.Filled.AccessTime,
            onValueChange = {},
            onClearClick = null,
            modifier = Modifier,
        )
    }
}
