@file:Suppress("MagicNumber")

package epicarchitect.breakbadhabits.uikit

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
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
import kotlinx.datetime.LocalTime

@Composable
fun TimeInputChip(
    selectedTime: LocalTime?,
    label: () -> String,
    icon: ImageVector,
    onValueChange: (LocalTime) -> Unit,
    onClearClick: () -> Unit,
    showClear: Boolean,
    modifier: Modifier = Modifier,
) {
    var showPicker by remember { mutableStateOf(false) }

    Box(modifier = modifier) {
        if (showPicker) {
            TimePickerDialog(
                initialTime = selectedTime,
                onDismiss = { showPicker = false },
                onConfirm = {
                    onValueChange(it)
                    showPicker = false
                },
                modifier = Modifier,
            )
        }

        InputChip(
            modifier = Modifier,
            selected = selectedTime != null,
            onClick = { showPicker = true },
            leadingIcon = {
                Icon(
                    modifier = Modifier.size(18.dp),
                    imageVector = if (selectedTime == null) Icons.Filled.Add else icon,
                    contentDescription = null,
                )
            },
            label = { Text(text = label()) },
            trailingIcon = if (selectedTime == null || !showClear) {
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
}

@Preview(widthDp = 360, heightDp = 120, name = "TimeInputChip selected")
@Composable
private fun TimeInputChipPreview() {
    PreviewTheme {
        TimeInputChip(
            selectedTime = LocalTime(16, 16),
            label = { "16:16" },
            icon = Icons.Filled.AccessTime,
            onValueChange = {},
            onClearClick = {},
            showClear = true,
            modifier = Modifier,
        )
    }
}
