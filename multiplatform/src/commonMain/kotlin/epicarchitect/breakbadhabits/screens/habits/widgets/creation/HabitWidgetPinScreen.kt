package epicarchitect.breakbadhabits.screens.habits.widgets.creation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import epicarchitect.breakbadhabits.database.HabitWidget
import epicarchitect.breakbadhabits.database.HabitWithLastEvent
import epicarchitect.breakbadhabits.infrastructure.AnalyticsOperator
import epicarchitect.breakbadhabits.infrastructure.AppDatabase
import epicarchitect.breakbadhabits.infrastructure.AppWidgetManager
import epicarchitect.breakbadhabits.uikit.AsyncAction
import epicarchitect.breakbadhabits.uikit.rememberAsyncAction
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlin.uuid.Uuid

@Composable
internal fun HabitWidgetPinScreen(
    onDone: () -> Unit,
    onCancel: () -> Unit,
    onOpenPremium: () -> Unit,
) {
    val habitsWithLastEvent by remember {
        AppDatabase.habitsDao.habitsWithLastEvent()
    }.collectAsState(null)
    val selectedHabitIds = remember { mutableStateOf(emptySet<Uuid>()) }
    var pinBaseline by remember { mutableStateOf<Set<Int>?>(null) }
    var pinHabitIds by remember { mutableStateOf<List<Uuid>?>(null) }
    var pinError by remember { mutableStateOf<Throwable?>(null) }
    var isAdded by remember { mutableStateOf(false) }

    val saveAction = rememberHabitWidgetPinAction(
        habits = habitsWithLastEvent,
        selectedHabitIds = selectedHabitIds.value,
        onPinStart = { widgetIds, habitIds ->
            pinBaseline = widgetIds
            pinHabitIds = habitIds
        },
        onPinError = { error -> pinError = error },
    )

    HabitWidgetPinSuccessWatcher(
        widgetIdsBeforePin = pinBaseline,
        habitIds = pinHabitIds,
        onAddSuccess = { isAdded = true },
    )

    HabitWidgetPremiumGate(
        onBack = onCancel,
        onOpenPremium = onOpenPremium,
    ) {
        HabitWidgetSelectionContent(
            habits = habitsWithLastEvent,
            isLoaded = true,
            selectedHabitIds = selectedHabitIds.value,
            isEditing = false,
            saveAction = saveAction,
            onCancel = onCancel,
            onSelectionChange = { habitId ->
                selectedHabitIds.value = selectedHabitIds.value.toggleHabit(habitId)
            },
        )
    }

    pinError?.let { error ->
        HabitWidgetAddErrorDialog(
            error = error,
            onDismiss = { pinError = null },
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
private fun rememberHabitWidgetPinAction(
    habits: List<HabitWithLastEvent>?,
    selectedHabitIds: Set<Uuid>,
    onPinStart: (Set<Int>, List<Uuid>) -> Unit,
    onPinError: (Throwable) -> Unit,
): AsyncAction = rememberAsyncAction {
    try {
        val widgetIdsBeforePin = AppDatabase.habitWidgetDao.habitWidgets()
            .first()
            .mapTo(mutableSetOf()) { it.systemId }
        val habitIds = habits
            ?.map { it.habit.id }
            ?.filter { it in selectedHabitIds }
            .orEmpty()

        AppWidgetManager.requestPin(habitIds)
        onPinStart(widgetIdsBeforePin, habitIds)
    } catch (cancellation: CancellationException) {
        throw cancellation
    } catch (exception: Exception) {
        AnalyticsOperator.logError(exception)
        onPinError(exception)
    }
}

@Composable
private fun HabitWidgetPinSuccessWatcher(
    widgetIdsBeforePin: Set<Int>?,
    habitIds: List<Uuid>?,
    onAddSuccess: () -> Unit,
) {
    val currentOnAddSuccess by rememberUpdatedState(onAddSuccess)

    LaunchedEffect(widgetIdsBeforePin, habitIds) {
        val baseline = widgetIdsBeforePin ?: return@LaunchedEffect
        val expectedHabitIds = habitIds ?: return@LaunchedEffect
        AppDatabase.habitWidgetDao.habitWidgets()
            .first { widgets ->
                hasNewWidgetForHabits(
                    widgets = widgets,
                    widgetIdsBeforePin = baseline,
                    habitIds = expectedHabitIds,
                )
            }
        currentOnAddSuccess()
    }
}

internal fun hasNewWidgetForHabits(
    widgets: List<HabitWidget>,
    widgetIdsBeforePin: Set<Int>,
    habitIds: List<Uuid>,
): Boolean = widgets.any { widget ->
    widget.systemId !in widgetIdsBeforePin && widget.habitIds.toSet() == habitIds.toSet()
}
