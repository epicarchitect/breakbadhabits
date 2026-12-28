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
import epicarchitect.breakbadhabits.database.HabitWithLastEvent
import epicarchitect.breakbadhabits.infrastructure.AnalyticsOperator
import epicarchitect.breakbadhabits.infrastructure.AppDatabase
import epicarchitect.breakbadhabits.infrastructure.AppWidgetManager
import epicarchitect.breakbadhabits.uikit.AsyncAction
import epicarchitect.breakbadhabits.uikit.rememberAsyncAction
import kotlinx.coroutines.flow.first
import kotlin.uuid.Uuid

@Composable
internal fun HabitsWidgetPinScreen(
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

    val saveAction = rememberHabitsWidgetPinAction(
        habits = habitsWithLastEvent,
        selectedHabitIds = selectedHabitIds,
        onPinStart = { widgetIds, habitIds ->
            pinBaseline = widgetIds.toIntArray()
            pinHabitIds = habitIds
            pinStarted = true
        },
        onPinError = { showPinError = true },
    )

    HabitsWidgetPinSuccessWatcher(
        widgetIdsBeforePin = pinBaseline.toSet().takeIf { pinStarted },
        habitIds = pinHabitIds.takeIf { pinStarted },
        onPinSuccess = onDone,
    )

    HabitsWidgetPremiumGate(
        onBack = onCancel,
        onOpenPremium = onOpenPremium,
    ) {
        HabitsWidgetSelectionContent(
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
        HabitsWidgetAddErrorDialog(
            onDismiss = { showPinError = false },
        )
    }
}

@Composable
private fun rememberHabitsWidgetPinAction(
    habits: List<HabitWithLastEvent>?,
    selectedHabitIds: Set<Uuid>,
    onPinStart: (Set<Int>, List<Uuid>) -> Unit,
    onPinError: () -> Unit,
): AsyncAction = rememberAsyncAction(
    onError = { exception ->
        AnalyticsOperator.logError(exception)
        onPinError()
    },
) {
    val widgetIdsBeforePin = AppDatabase.habitsWidgetDao.habitsWidgets()
        .first()
        .mapTo(mutableSetOf()) { it.systemId }
    val habitIds = habits
        ?.map { it.habit.id }
        ?.filter { it in selectedHabitIds }
        .orEmpty()

    AppWidgetManager.requestPin(habitIds)
    onPinStart(widgetIdsBeforePin, habitIds)
}

@Composable
private fun HabitsWidgetPinSuccessWatcher(
    widgetIdsBeforePin: Set<Int>?,
    habitIds: List<Uuid>?,
    onPinSuccess: () -> Unit,
) {
    val currentOnPinSuccess by rememberUpdatedState(onPinSuccess)

    LaunchedEffect(widgetIdsBeforePin, habitIds) {
        val baseline = widgetIdsBeforePin ?: return@LaunchedEffect
        val expectedHabitIds = habitIds ?: return@LaunchedEffect
        if (expectedHabitIds.isEmpty()) return@LaunchedEffect
        AppDatabase.habitsWidgetDao.habitsWidgets()
            .first { widgets ->
                widgets.any { widget ->
                    widget.systemId !in baseline &&
                        widget.habitIds.toSet() == expectedHabitIds.toSet()
                }
            }
        currentOnPinSuccess()
    }
}
