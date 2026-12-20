package epicarchitect.breakbadhabits.screens.habits.widgets.creation

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.saveable.Saver
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import epicarchitect.breakbadhabits.database.Habit
import epicarchitect.breakbadhabits.database.HabitWithLastEvent
import epicarchitect.breakbadhabits.habits.HabitIcons
import epicarchitect.breakbadhabits.resources.Res
import epicarchitect.breakbadhabits.resources.habit_widget_add
import epicarchitect.breakbadhabits.resources.habit_widget_creation_title
import epicarchitect.breakbadhabits.resources.habit_widget_empty_habits
import epicarchitect.breakbadhabits.resources.habit_widget_save_changes
import epicarchitect.breakbadhabits.uikit.AdaptiveContent
import epicarchitect.breakbadhabits.uikit.AdaptiveContentWidth
import epicarchitect.breakbadhabits.uikit.AppIconTile
import epicarchitect.breakbadhabits.uikit.AppTopBar
import epicarchitect.breakbadhabits.uikit.AsyncAction
import epicarchitect.breakbadhabits.uikit.AsyncPrimaryButton
import epicarchitect.breakbadhabits.uikit.PreviewTheme
import epicarchitect.breakbadhabits.uikit.screenBottomPadding
import org.jetbrains.compose.resources.stringResource
import kotlin.uuid.Uuid

@Composable
internal fun HabitWidgetSelectionContent(
    habits: List<HabitWithLastEvent>?,
    isLoaded: Boolean,
    selectedHabitIds: Set<Uuid>,
    isEditing: Boolean,
    saveAction: AsyncAction,
    onCancel: () -> Unit,
    onSelectionChange: (Uuid) -> Unit,
) {
    val screenBottom = screenBottomPadding(
        bottomPadding = 24.dp,
        horizontalPadding = 16.dp,
        contentWidth = AdaptiveContentWidth.Reading.maxWidth,
    )
    val listState = rememberLazyListState()

    Column(modifier = Modifier.fillMaxSize()) {
        HabitWidgetCreationTopBar(onCancel = onCancel)
        AdaptiveContent(modifier = Modifier.weight(1f)) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    bottom = screenBottom,
                ),
                state = listState,
            ) {
                if (isLoaded.not() || habits == null) {
                    item(key = "loading") {
                        WidgetCreationLoading(Modifier.fillMaxWidth().height(240.dp))
                    }
                } else {
                    habitWidgetCreationItems(
                        habits = habits,
                        selectedHabitIds = selectedHabitIds,
                        isEditing = isEditing,
                        saveAction = saveAction,
                        onSelectionChange = onSelectionChange,
                    )
                }
            }
        }
    }
}

internal val HabitIdSetSaver = Saver<Set<Uuid>, ArrayList<String>>(
    save = { ids -> ArrayList(ids.map(Uuid::toString)) },
    restore = { ids -> ids.mapTo(destination = mutableSetOf(), transform = Uuid::parse) },
)

internal val HabitIdListSaver = Saver<List<Uuid>, ArrayList<String>>(
    save = { ids -> ArrayList(ids.map(Uuid::toString)) },
    restore = { ids -> ids.map(Uuid::parse) },
)

internal fun Set<Uuid>.toggleHabit(habitId: Uuid): Set<Uuid> = if (habitId in this) {
    this - habitId
} else {
    this + habitId
}

@Composable
private fun HabitWidgetCreationTopBar(onCancel: () -> Unit) {
    AppTopBar(
        title = stringResource(Res.string.habit_widget_creation_title),
        navigationIcon = {
            IconButton(onClick = onCancel) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = null,
                )
            }
        },
    )
}

private fun LazyListScope.habitWidgetCreationItems(
    habits: List<HabitWithLastEvent>,
    selectedHabitIds: Set<Uuid>,
    isEditing: Boolean,
    saveAction: AsyncAction,
    onSelectionChange: (Uuid) -> Unit,
) {
    if (habits.isEmpty()) {
        item(key = "empty_habits") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, top = 16.dp, end = 16.dp),
            ) {
                EmptyHabitsCard()
            }
        }
    } else {
        items(
            items = habits,
            key = { habitWithLastEvent -> habitWithLastEvent.habit.id.toString() },
            contentType = { "habit" },
        ) { habitWithLastEvent ->
            HabitSelectionRow(
                habitWithLastEvent = habitWithLastEvent,
                selected = habitWithLastEvent.habit.id in selectedHabitIds,
                onToggle = {
                    onSelectionChange(habitWithLastEvent.habit.id)
                },
            )
        }
    }

    item(key = "cta") {
        HabitWidgetCreationCta(
            isEditing = isEditing,
            saveAction = saveAction,
            enabled = selectedHabitIds.isNotEmpty(),
        )
    }
}

@Composable
private fun HabitWidgetCreationCta(
    isEditing: Boolean,
    saveAction: AsyncAction,
    enabled: Boolean,
) {
    AsyncPrimaryButton(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                start = 16.dp,
                top = 24.dp,
                end = 16.dp,
                bottom = 24.dp,
            ),
        action = saveAction,
        text = stringResource(
            if (isEditing) {
                Res.string.habit_widget_save_changes
            } else {
                Res.string.habit_widget_add
            },
        ),
        enabled = enabled,
    )
}

@Composable
internal fun WidgetCreationLoading(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        CircularProgressIndicator()
    }
}

@Composable
internal fun HabitSelectionRow(
    habitWithLastEvent: HabitWithLastEvent,
    selected: Boolean,
    onToggle: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                horizontal = 16.dp,
                vertical = 4.dp,
            ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .toggleable(
                    value = selected,
                    role = Role.Checkbox,
                    onValueChange = { onToggle() },
                )
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AppIconTile(
                imageVector = HabitIcons.getById(habitWithLastEvent.habit.iconId).imageVector,
                selected = selected,
            )
            Text(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp),
                text = habitWithLastEvent.habit.name,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            SelectionIndicator(selected = selected)
        }
    }
}

@Composable
private fun SelectionIndicator(selected: Boolean) {
    val backgroundColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.primary
        } else {
            Color.Transparent
        },
        label = "widgetHabitSelectionBackground",
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.outlineVariant
        },
        label = "widgetHabitSelectionBorder",
    )

    Box(
        modifier = Modifier
            .size(24.dp)
            .clip(CircleShape)
            .background(backgroundColor)
            .border(width = 1.5.dp, color = borderColor, shape = CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (selected) {
            Icon(
                modifier = Modifier.size(15.dp),
                imageVector = Icons.Filled.Check,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimary,
            )
        }
    }
}

@Composable
internal fun EmptyHabitsCard() {
    Card(
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 28.dp),
            text = stringResource(Res.string.habit_widget_empty_habits),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Preview(locale = "en")
@Preview(locale = "ru")
@Composable
private fun WidgetCreationComponentsPreview() {
    PreviewTheme {
        Column(Modifier.padding(16.dp)) {
            WidgetCreationLoading(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(80.dp),
            )
            HabitSelectionRow(
                habitWithLastEvent = HabitWithLastEvent(
                    habit = Habit(id = Uuid.random(), name = "Курение", iconId = 0),
                    lastEventEndTime = null,
                ),
                selected = true,
                onToggle = {},
            )
            EmptyHabitsCard()
            AsyncPrimaryButton(
                modifier = Modifier.fillMaxWidth(),
                action = PreviewIdleAction,
                text = "Добавить на виджет",
            )
            Spacer(Modifier.height(12.dp))
            AsyncPrimaryButton(
                modifier = Modifier.fillMaxWidth(),
                action = PreviewRunningAction,
                text = "Сохранение",
            )
        }
    }
}

@Composable
private fun HabitWidgetSelectionContentPreviewContent(isEditing: Boolean) {
    val firstHabitId = Uuid.parse("00000000-0000-0000-0000-000000000001")
    val secondHabitId = Uuid.parse("00000000-0000-0000-0000-000000000002")
    HabitWidgetSelectionContent(
        habits = listOf(
            HabitWithLastEvent(
                habit = Habit(id = firstHabitId, name = "Курение", iconId = 0),
                lastEventEndTime = null,
            ),
            HabitWithLastEvent(
                habit = Habit(
                    id = secondHabitId,
                    name = "Сладкое после обеда и поздний перекус перед сном",
                    iconId = 1,
                ),
                lastEventEndTime = null,
            ),
        ),
        isLoaded = true,
        selectedHabitIds = setOf(firstHabitId),
        isEditing = isEditing,
        saveAction = PreviewIdleAction,
        onCancel = {},
        onSelectionChange = {},
    )
}

@Preview(locale = "en")
@Preview(locale = "ru")
@Preview(locale = "ru", fontScale = 2f)
@Composable
private fun HabitWidgetSelectionContentPreview() {
    PreviewTheme {
        HabitWidgetSelectionContentPreviewContent(isEditing = false)
    }
}

@Preview(locale = "en")
@Preview(locale = "ru")
@Composable
private fun HabitWidgetSelectionContentEditingPreview() {
    PreviewTheme {
        HabitWidgetSelectionContentPreviewContent(isEditing = true)
    }
}

private object PreviewIdleAction : AsyncAction {
    override val isRunning = false
    override fun invoke() = Unit
}

private object PreviewRunningAction : AsyncAction {
    override val isRunning = true
    override fun invoke() = Unit
}

@Preview
@Composable
private fun SelectionIndicatorPreview() {
    PreviewTheme {
        Row(Modifier.padding(16.dp)) {
            SelectionIndicator(selected = true)
            Spacer(Modifier.width(16.dp))
            SelectionIndicator(selected = false)
        }
    }
}
