package epicarchitect.breakbadhabits.screens.habits.widgets.creation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import epicarchitect.breakbadhabits.database.HabitWithLastEvent
import epicarchitect.breakbadhabits.database.HabitsWidget
import epicarchitect.breakbadhabits.habits.HabitsStateHolder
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
    val habitsWithLastEvent = HabitsStateHolder.habitsWithLastEvent.collectAsStateWithLifecycle().value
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
        if (isLoaded) return@LaunchedEffect

        val existingWidget = AppDatabase.habitsWidgetDao.widgetBySystemId(systemWidgetId)
        val existingHabitIds = habitsWithLastEvent.mapTo(mutableSetOf()) { it.habit.id }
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

    AppDatabase.habitsWidgetDao.save(
        HabitsWidget(
            systemId = systemWidgetId,
            habitIds = habitIds,
        ),
    )
    onDone()
}
