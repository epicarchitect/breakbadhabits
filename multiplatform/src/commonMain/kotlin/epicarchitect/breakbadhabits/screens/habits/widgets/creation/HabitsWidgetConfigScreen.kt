package epicarchitect.breakbadhabits.screens.habits.widgets.creation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import epicarchitect.breakbadhabits.database.HabitWithLastEvent
import epicarchitect.breakbadhabits.database.saveWidget
import epicarchitect.breakbadhabits.infrastructure.AnalyticsOperator
import epicarchitect.breakbadhabits.infrastructure.AppDatabase
import epicarchitect.breakbadhabits.uikit.AsyncAction
import epicarchitect.breakbadhabits.uikit.rememberAsyncAction
import kotlin.uuid.Uuid

@Composable
internal fun HabitsWidgetConfigScreen(
    systemWidgetId: Int,
    onDone: () -> Unit,
    onCancel: () -> Unit,
    onOpenPremium: () -> Unit,
) {
    val habitsWithLastEvent by remember {
        AppDatabase.habitsDao.habitsWithLastEvent()
    }.collectAsState(null)
    var selectedHabitIds by rememberSaveable(stateSaver = HabitIdSetSaver) {
        mutableStateOf(emptySet())
    }
    var isEditing by rememberSaveable(systemWidgetId) { mutableStateOf(false) }
    var isLoaded by rememberSaveable(systemWidgetId) { mutableStateOf(false) }
    var showSaveError by rememberSaveable { mutableStateOf(false) }

    val saveAction = rememberHabitsWidgetConfigSaveAction(
        systemWidgetId = systemWidgetId,
        habits = habitsWithLastEvent,
        selectedHabitIds = selectedHabitIds,
        onDone = onDone,
        onSaveError = { showSaveError = true },
    )

    LaunchedEffect(systemWidgetId, habitsWithLastEvent, isLoaded) {
        val habits = habitsWithLastEvent ?: return@LaunchedEffect
        if (isLoaded) return@LaunchedEffect

        val existingWidget = AppDatabase.habitsWidgetDao.widgetBySystemId(systemWidgetId)
        val existingHabitIds = habits.mapTo(mutableSetOf()) { it.habit.id }
        isEditing = existingWidget != null
        selectedHabitIds = existingWidget?.habitIds
            ?.filter { it in existingHabitIds }
            ?.toSet()
            .orEmpty()
        isLoaded = true
    }

    HabitsWidgetPremiumGate(
        onBack = onCancel,
        onOpenPremium = onOpenPremium,
    ) {
        HabitsWidgetSelectionContent(
            habits = habitsWithLastEvent,
            isLoaded = isLoaded,
            selectedHabitIds = selectedHabitIds,
            isEditing = isEditing,
            saveAction = saveAction,
            onCancel = onCancel,
            onSelectionChange = { habitId ->
                selectedHabitIds = selectedHabitIds.toggleHabit(habitId)
            },
        )
    }

    if (showSaveError) {
        HabitsWidgetSaveErrorDialog(
            onDismiss = { showSaveError = false },
            onRetry = {
                showSaveError = false
                saveAction.invoke()
            },
        )
    }
}

@Composable
private fun rememberHabitsWidgetConfigSaveAction(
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

    AppDatabase.habitsWidgetDao.saveWidget(
        systemId = systemWidgetId,
        habitIds = habitIds,
    )
    onDone()
}
