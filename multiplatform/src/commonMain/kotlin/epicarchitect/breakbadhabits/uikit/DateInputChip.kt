@file:Suppress("MagicNumber")

package epicarchitect.breakbadhabits.uikit

import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone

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
            modifier = Modifier,
        )
    }

    InputChip(
        modifier = modifier,
        selected = selectedDate != null,
        onClick = { showPicker = true },
        leadingIcon = {
            Icon(
                modifier = Modifier.size(18.dp),
                imageVector = if (selectedDate == null) Icons.Filled.Add else icon,
                contentDescription = null,
            )
        },
        label = { Text(text = label()) },
        trailingIcon = if (selectedDate == null || onClearClick == null) {
            null
        } else {
            {
                IconButton(
                    modifier = Modifier.size(18.dp),
                    onClick = onClearClick,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Clear,
                        contentDescription = null,
                    )
                }
            }
        },
    )
}

@Preview(widthDp = 360, heightDp = 120, name = "DateInputChip selected")
@Composable
private fun DateInputChipPreview() {
    PreviewTheme {
        DateInputChip(
            selectedDate = LocalDate(year = 2026, month = 11, day = 28),
            label = { "28 ноября 2026" },
            icon = Icons.Filled.Today,
            maxDate = LocalDate(year = 2026, month = 11, day = 28),
            timeZone = TimeZone.currentSystemDefault(),
            onValueChange = {},
            onClearClick = {},
            modifier = Modifier,
        )
    }
}
