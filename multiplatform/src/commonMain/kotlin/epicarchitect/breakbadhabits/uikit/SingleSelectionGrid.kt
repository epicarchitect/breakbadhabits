package epicarchitect.breakbadhabits.uikit

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList

private val SelectionCellMinSize = 48.dp
private val SelectionCellSpacing = 8.dp

@Composable
fun <T> SingleSelectionGrid(
    items: ImmutableList<T>,
    selectedItem: T?,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    maxItemsInRow: Int = 10,
    cell: @Composable BoxScope.(T) -> Unit,
) {
    Layout(
        modifier = modifier,
        content = {
            items.forEach { item ->
                SingleSelectionCell(
                    item = item,
                    selected = item == selectedItem,
                    onSelect = onSelect,
                    cell = cell,
                )
            }
        },
    ) { measurables, constraints ->
        val spacing = SelectionCellSpacing.roundToPx()
        val minCellSize = SelectionCellMinSize.roundToPx()
        val width = constraints.maxWidth
        val itemsInRow = ((width + spacing) / (minCellSize + spacing))
            .coerceIn(minimumValue = 1, maximumValue = maxItemsInRow)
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
private fun <T> SingleSelectionCell(
    item: T,
    selected: Boolean,
    onSelect: (T) -> Unit,
    cell: @Composable BoxScope.(T) -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxSize(),
        shape = MaterialTheme.shapes.medium,
        onClick = {
            onSelect(item)
        },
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
            cell(item)
        }
    }
}

@Preview
@Composable
private fun SingleSelectionGridCompactPreview() {
    PreviewTheme {
        SingleSelectionGrid(
            modifier = Modifier.fillMaxWidth(),
            items = (1..20).toList().toImmutableList(),
            selectedItem = 4,
            onSelect = {},
            cell = { item ->
                Text(
                    text = item.toString(),
                    style = MaterialTheme.typography.labelMedium,
                )
            },
        )
    }
}

@Preview
@Composable
private fun SingleSelectionGridWidePreview() {
    PreviewTheme {
        SingleSelectionGrid(
            modifier = Modifier.fillMaxWidth(),
            items = (1..20).toList().toImmutableList(),
            selectedItem = 4,
            onSelect = {},
            cell = { item ->
                Text(
                    text = item.toString(),
                    style = MaterialTheme.typography.labelMedium,
                )
            },
        )
    }
}
