package epicarchitect.breakbadhabits.screens.habits.widgets.creation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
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
    var selectedHabitIds by rememberSaveable(stateSaver = HabitIdSetSaver) {
        mutableStateOf(emptySet())
    }
    var pinStarted by rememberSaveable { mutableStateOf(false) }
    var pinBaseline by rememberSaveable { mutableStateOf(intArrayOf()) }
    var pinHabitIds by rememberSaveable(stateSaver = HabitIdListSaver) {
        mutableStateOf(emptyList())
    }
    var showPinError by rememberSaveable { mutableStateOf(false) }

    val saveAction = rememberHabitWidgetPinAction(
        habits = habitsWithLastEvent,
        selectedHabitIds = selectedHabitIds,
        onPinStart = { widgetIds, habitIds ->
            pinBaseline = widgetIds.toIntArray()
            pinHabitIds = habitIds
            pinStarted = true
        },
        onPinError = { showPinError = true },
    )

    HabitWidgetPinSuccessWatcher(
        widgetIdsBeforePin = pinBaseline.toSet().takeIf { pinStarted },
        habitIds = pinHabitIds.takeIf { pinStarted },
        onPinSuccess = onDone,
    )

    HabitWidgetPremiumGate(
        onBack = onCancel,
        onOpenPremium = onOpenPremium,
    ) {
        HabitWidgetSelectionContent(
            habits = habitsWithLastEvent,
            isLoaded = true,
            selectedHabitIds = selectedHabitIds,
            isEditing = false,
            saveAction = saveAction,
            onCancel = onCancel,
            onSelectionChange = { habitId ->
                selectedHabitIds = selectedHabitIds.toggleHabit(habitId)
            },
        )
    }

    if (showPinError) {
        HabitWidgetAddErrorDialog(
            onDismiss = { showPinError = false },
        )
    }
}

@Composable
private fun rememberHabitWidgetPinAction(
    habits: List<HabitWithLastEvent>?,
    selectedHabitIds: Set<Uuid>,
    onPinStart: (Set<Int>, List<Uuid>) -> Unit,
    onPinError: () -> Unit,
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
        onPinError()
    }
}

@Composable
private fun HabitWidgetPinSuccessWatcher(
    widgetIdsBeforePin: Set<Int>?,
    habitIds: List<Uuid>?,
    onPinSuccess: () -> Unit,
) {
    val currentOnPinSuccess by rememberUpdatedState(onPinSuccess)

    LaunchedEffect(widgetIdsBeforePin, habitIds) {
        val baseline = widgetIdsBeforePin ?: return@LaunchedEffect
        val expectedHabitIds = habitIds ?: return@LaunchedEffect
        if (expectedHabitIds.isEmpty()) return@LaunchedEffect
        AppDatabase.habitWidgetDao.habitWidgets()
            .first { widgets ->
                hasNewWidgetForHabits(
                    widgets = widgets,
                    widgetIdsBeforePin = baseline,
                    habitIds = expectedHabitIds,
                )
            }
        currentOnPinSuccess()
    }
}

internal fun hasNewWidgetForHabits(
    widgets: List<HabitWidget>,
    widgetIdsBeforePin: Set<Int>,
    habitIds: List<Uuid>,
): Boolean = widgets.any { widget ->
    widget.systemId !in widgetIdsBeforePin && widget.habitIds.toSet() == habitIds.toSet()
}
