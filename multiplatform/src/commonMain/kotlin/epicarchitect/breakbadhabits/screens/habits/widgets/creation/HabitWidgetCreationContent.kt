package epicarchitect.breakbadhabits.screens.habits.widgets.creation

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import epicarchitect.breakbadhabits.database.HabitWidget
import epicarchitect.breakbadhabits.database.HabitWithLastEvent
import epicarchitect.breakbadhabits.infrastructure.AppDatabase
import epicarchitect.breakbadhabits.resources.Res
import epicarchitect.breakbadhabits.resources.habit_widget_add
import epicarchitect.breakbadhabits.resources.habit_widget_creation_title
import epicarchitect.breakbadhabits.resources.habit_widget_save_changes
import epicarchitect.breakbadhabits.uikit.AppTopBar
import epicarchitect.breakbadhabits.uikit.AsyncAction
import epicarchitect.breakbadhabits.uikit.AsyncPrimaryButton
import epicarchitect.breakbadhabits.uikit.rememberAsyncAction
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import org.jetbrains.compose.resources.stringResource
import kotlin.uuid.Uuid

@Composable
internal fun HabitWidgetCreationContent(
    systemWidgetId: Int,
    onDone: () -> Unit,
    onCancel: () -> Unit,
) {
    val habitsWithLastEvent by remember {
        AppDatabase.habitsDao.habitsWithLastEvent()
    }.collectAsState(null)
    val selectedHabitIds = remember { mutableStateListOf<Uuid>() }
    var isEditing by remember { mutableStateOf(false) }
    var isLoaded by remember(systemWidgetId) { mutableStateOf(false) }
    val saveAction = rememberHabitWidgetSaveAction(
        systemWidgetId,
        habitsWithLastEvent?.toImmutableList(),
        selectedHabitIds.toImmutableList(),
        onDone,
    )

    LaunchedEffect(systemWidgetId, habitsWithLastEvent) {
        val habits = habitsWithLastEvent ?: return@LaunchedEffect
        if (isLoaded) return@LaunchedEffect

        val existingWidget = AppDatabase.habitWidgetDao.widgetBySystemId(systemWidgetId)
        if (existingWidget != null) {
            val existingHabitIds = habits.mapTo(mutableSetOf()) { it.habit.id }
            isEditing = true
            selectedHabitIds.clear()
            selectedHabitIds.addAll(existingWidget.habitIds.filter { it in existingHabitIds })
        }
        isLoaded = true
    }

    val navigationBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val listState = rememberLazyListState()
    val habits = habitsWithLastEvent

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            bottom = navigationBarBottom,
        ),
        state = listState,
    ) {
        item(key = "top_bar") { HabitWidgetCreationTopBar(onCancel = onCancel) }
        if (isLoaded.not() || habits == null) {
            item(key = "loading") {
                WidgetCreationItem {
                    WidgetCreationLoading(Modifier.fillMaxWidth().height(240.dp))
                }
            }
        } else {
            habitWidgetCreationItems(
                habits = habits,
                selectedHabitIds = selectedHabitIds,
                isEditing = isEditing,
                saveAction = saveAction,
            )
        }
    }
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
    selectedHabitIds: MutableList<Uuid>,
    isEditing: Boolean,
    saveAction: AsyncAction,
) {
    if (habits.isEmpty()) {
        item(key = "empty_habits") {
            WidgetCreationItem(
                modifier = Modifier.padding(
                    start = 16.dp,
                    top = 16.dp,
                    end = 16.dp,
                ),
            ) {
                EmptyHabitsCard()
            }
        }
    } else {
        items(
            items = habits,
            key = { habitWithLastEvent -> habitWithLastEvent.habit.id },
        ) { habitWithLastEvent ->
            WidgetCreationItem {
                HabitSelectionRow(
                    habitWithLastEvent = habitWithLastEvent,
                    selected = habitWithLastEvent.habit.id in selectedHabitIds,
                    onToggle = {
                        val habitId = habitWithLastEvent.habit.id
                        if (habitId in selectedHabitIds) {
                            selectedHabitIds.remove(habitId)
                        } else {
                            selectedHabitIds.add(habitId)
                        }
                    },
                )
            }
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
    WidgetCreationItem(
        modifier = Modifier.padding(
            start = 16.dp,
            top = 24.dp,
            end = 16.dp,
            bottom = 24.dp,
        ),
    ) {
        AsyncPrimaryButton(
            modifier = Modifier.fillMaxWidth(),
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
}

@Composable
private fun rememberHabitWidgetSaveAction(
    systemWidgetId: Int,
    habits: ImmutableList<HabitWithLastEvent>?,
    selectedHabitIds: ImmutableList<Uuid>,
    onDone: () -> Unit,
): AsyncAction = rememberAsyncAction {
    val existingWidget = AppDatabase.habitWidgetDao
        .widgetBySystemId(systemWidgetId)
    AppDatabase.habitWidgetDao.save(
        HabitWidget(
            systemId = systemWidgetId,
            habitIds = habits
                ?.map { it.habit.id }
                ?.filter { it in selectedHabitIds }
                .orEmpty(),
        ).apply {
            id = existingWidget?.id ?: 0
        },
    )
    onDone()
}
