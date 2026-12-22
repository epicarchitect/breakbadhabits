package epicarchitect.breakbadhabits.uikit

import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp

@Composable
internal fun SelectionInputChip(
    selected: Boolean,
    label: () -> String,
    icon: ImageVector,
    onClearClick: (() -> Unit)?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    InputChip(
        modifier = modifier,
        selected = selected,
        onClick = onClick,
        leadingIcon = {
            Icon(
                modifier = Modifier.size(18.dp),
                imageVector = if (selected) icon else Icons.Filled.Add,
                contentDescription = null,
            )
        },
        label = { Text(text = label()) },
        trailingIcon = if (!selected || onClearClick == null) {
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
