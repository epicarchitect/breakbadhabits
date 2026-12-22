package epicarchitect.breakbadhabits.uikit

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import epicarchitect.breakbadhabits.habits.HabitIcon
import kotlinx.collections.immutable.ImmutableList

private const val MaxItemsInRow = 6
private val SelectionCellMinSize = 48.dp
private val SelectionCellSpacing = 8.dp

@Composable
internal fun HabitIconSelectionGrid(
    items: ImmutableList<HabitIcon>,
    selectedItem: HabitIcon,
    onSelect: (HabitIcon) -> Unit,
    modifier: Modifier = Modifier,
) {
    Layout(
        modifier = modifier,
        content = {
            items.forEach { item ->
                HabitIconSelectionCell(
                    item = item,
                    selected = item == selectedItem,
                    onSelect = onSelect,
                )
            }
        },
    ) { measurables, constraints ->
        val spacing = SelectionCellSpacing.roundToPx()
        val minCellSize = SelectionCellMinSize.roundToPx()
        val width = constraints.maxWidth
        val itemsInRow = ((width + spacing) / (minCellSize + spacing))
            .coerceIn(minimumValue = 1, maximumValue = MaxItemsInRow)
        val cellSize = (width - spacing * (itemsInRow - 1)) / itemsInRow
        val cellConstraints = Constraints.fixed(width = cellSize, height = cellSize)
        val placeables = measurables.map { it.measure(cellConstraints) }
        val rows = (placeables.size + itemsInRow - 1) / itemsInRow
        val height = if (rows == 0) {
            0
        } else {
            rows * cellSize + (rows - 1) * spacing
        }

        layout(width = width, height = height) {
            placeables.forEachIndexed { index, placeable ->
                val row = index / itemsInRow
                val column = index % itemsInRow
                placeable.placeRelative(
                    x = column * (cellSize + spacing),
                    y = row * (cellSize + spacing),
                )
            }
        }
    }
}

@Composable
private fun HabitIconSelectionCell(
    item: HabitIcon,
    selected: Boolean,
    onSelect: (HabitIcon) -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxSize(),
        shape = MaterialTheme.shapes.medium,
        onClick = { onSelect(item) },
        colors = CardDefaults.cardColors(
            containerColor = if (selected) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.20f)
            } else {
                MaterialTheme.colorScheme.surfaceContainerHigh
            },
            contentColor = if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
        ),
        elevation = CardDefaults.cardElevation(0.dp),
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                modifier = Modifier.size(24.dp),
                imageVector = item.imageVector,
                contentDescription = null,
            )
        }
    }
}
