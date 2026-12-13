package epicarchitect.breakbadhabits.screens.habits.widgets.creation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import epicarchitect.breakbadhabits.database.HabitWidget
import epicarchitect.breakbadhabits.database.HabitWithLastEvent
import epicarchitect.breakbadhabits.infrastructure.AppDatabase
import epicarchitect.breakbadhabits.uikit.AsyncAction
import epicarchitect.breakbadhabits.uikit.rememberAsyncAction
import kotlin.uuid.Uuid

@Composable
internal fun HabitWidgetConfigScreen(
    systemWidgetId: Int,
    onDone: () -> Unit,
    onCancel: () -> Unit,
    onOpenPremium: () -> Unit,
) {
    val habitsWithLastEvent by remember {
        AppDatabase.habitsDao.habitsWithLastEvent()
    }.collectAsState(null)
    val selectedHabitIds = remember { mutableStateOf(emptySet<Uuid>()) }
    var isEditing by remember { mutableStateOf(false) }
    var isLoaded by remember(systemWidgetId) { mutableStateOf(false) }
    var isAdded by remember { mutableStateOf(false) }

    val saveAction = rememberHabitWidgetConfigSaveAction(
        systemWidgetId = systemWidgetId,
        habits = habitsWithLastEvent,
        selectedHabitIds = selectedHabitIds.value,
        isEditing = isEditing,
        onDone = onDone,
        onAddSuccess = { isAdded = true },
    )

    LaunchedEffect(systemWidgetId, habitsWithLastEvent) {
        val habits = habitsWithLastEvent
        if (habits != null && isLoaded.not()) {
            val existingWidget = AppDatabase.habitWidgetDao.widgetBySystemId(systemWidgetId)
            if (existingWidget != null) {
                val existingHabitIds = habits.mapTo(mutableSetOf()) { it.habit.id }
                isEditing = true
                selectedHabitIds.value = existingWidget.habitIds.filter { it in existingHabitIds }.toSet()
            }
            isLoaded = true
        }
    }

    HabitWidgetPremiumGate(
        onBack = onCancel,
        onOpenPremium = onOpenPremium,
    ) {
        HabitWidgetSelectionContent(
            habits = habitsWithLastEvent,
            isLoaded = isLoaded,
            selectedHabitIds = selectedHabitIds.value,
            isEditing = isEditing,
            saveAction = saveAction,
            onCancel = onCancel,
            onSelectionChange = { habitId ->
                selectedHabitIds.value = selectedHabitIds.value.toggleHabit(habitId)
            },
        )
    }

    if (isAdded) {
        HabitWidgetAddSuccessDialog(
            onDismiss = {
                isAdded = false
                onDone()
            },
        )
    }
}

@Composable
private fun rememberHabitWidgetConfigSaveAction(
    systemWidgetId: Int,
    habits: List<HabitWithLastEvent>?,
    selectedHabitIds: Set<Uuid>,
    isEditing: Boolean,
    onDone: () -> Unit,
    onAddSuccess: () -> Unit,
): AsyncAction = rememberAsyncAction {
    val habitIds = habits
        ?.map { it.habit.id }
        ?.filter { it in selectedHabitIds }
        .orEmpty()

    val existingWidget = AppDatabase.habitWidgetDao
        .widgetBySystemId(systemWidgetId)
    AppDatabase.habitWidgetDao.save(
        HabitWidget(
            systemId = systemWidgetId,
            habitIds = habitIds,
        ).apply {
            id = existingWidget?.id ?: 0
        },
    )
    if (isEditing) {
        onDone()
    } else {
        onAddSuccess()
    }
}
