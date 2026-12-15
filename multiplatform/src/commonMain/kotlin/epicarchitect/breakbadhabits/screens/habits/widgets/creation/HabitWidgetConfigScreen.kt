package epicarchitect.breakbadhabits.screens.habits.widgets.creation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import epicarchitect.breakbadhabits.database.HabitWithLastEvent
import epicarchitect.breakbadhabits.database.saveWidget
import epicarchitect.breakbadhabits.infrastructure.AnalyticsOperator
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
    var showSaveError by remember { mutableStateOf(false) }

    val saveAction = rememberHabitWidgetConfigSaveAction(
        systemWidgetId = systemWidgetId,
        habits = habitsWithLastEvent,
        selectedHabitIds = selectedHabitIds.value,
        onDone = onDone,
        onSaveError = { showSaveError = true },
    )

    HabitWidgetConfigInitialStateEffect(
        systemWidgetId = systemWidgetId,
        habits = habitsWithLastEvent,
        onLoad = { editing, habitIds ->
            isEditing = editing
            selectedHabitIds.value = habitIds
            isLoaded = true
        },
    )

    HabitWidgetConfigContent(
        habits = habitsWithLastEvent,
        isLoaded = isLoaded,
        selectedHabitIds = selectedHabitIds.value,
        isEditing = isEditing,
        saveAction = saveAction,
        onCancel = onCancel,
        onOpenPremium = onOpenPremium,
        onSelectionChange = { habitId ->
            selectedHabitIds.value = selectedHabitIds.value.toggleHabit(habitId)
        },
    )

    if (showSaveError) {
        HabitWidgetAddErrorDialog(
            onDismiss = { showSaveError = false },
        )
    }
}

@Composable
private fun HabitWidgetConfigInitialStateEffect(
    systemWidgetId: Int,
    habits: List<HabitWithLastEvent>?,
    onLoad: (Boolean, Set<Uuid>) -> Unit,
) {
    val currentOnLoad by rememberUpdatedState(onLoad)
    var loaded by remember(systemWidgetId) { mutableStateOf(false) }

    LaunchedEffect(systemWidgetId, habits) {
        if (habits != null && loaded.not()) {
            val existingWidget = AppDatabase.habitWidgetDao.widgetBySystemId(systemWidgetId)
            val existingHabitIds = habits.mapTo(mutableSetOf()) { it.habit.id }
            currentOnLoad(
                existingWidget != null,
                existingWidget?.habitIds?.filter { it in existingHabitIds }?.toSet().orEmpty(),
            )
            loaded = true
        }
    }
}

@Composable
private fun HabitWidgetConfigContent(
    habits: List<HabitWithLastEvent>?,
    isLoaded: Boolean,
    selectedHabitIds: Set<Uuid>,
    isEditing: Boolean,
    saveAction: AsyncAction,
    onCancel: () -> Unit,
    onOpenPremium: () -> Unit,
    onSelectionChange: (Uuid) -> Unit,
) {
    HabitWidgetPremiumGate(
        onBack = onCancel,
        onOpenPremium = onOpenPremium,
    ) {
        HabitWidgetSelectionContent(
            habits = habits,
            isLoaded = isLoaded,
            selectedHabitIds = selectedHabitIds,
            isEditing = isEditing,
            saveAction = saveAction,
            onCancel = onCancel,
            onSelectionChange = onSelectionChange,
        )
    }
}

@Composable
private fun rememberHabitWidgetConfigSaveAction(
    systemWidgetId: Int,
    habits: List<HabitWithLastEvent>?,
    selectedHabitIds: Set<Uuid>,
    onDone: () -> Unit,
    onSaveError: () -> Unit,
): AsyncAction = rememberAsyncAction(
    onError = { exception ->
        AnalyticsOperator.logError(exception)
        onSaveError()
    },
) {
    val habitIds = habits
        ?.map { it.habit.id }
        ?.filter { it in selectedHabitIds }
        .orEmpty()

    AppDatabase.habitWidgetDao.saveWidget(
        systemId = systemWidgetId,
        habitIds = habitIds,
    )
    onDone()
}
