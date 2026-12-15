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
    var saveError by remember { mutableStateOf<Throwable?>(null) }

    val saveAction = rememberHabitWidgetConfigSaveAction(
        systemWidgetId = systemWidgetId,
        habits = habitsWithLastEvent,
        selectedHabitIds = selectedHabitIds.value,
        isEditing = isEditing,
        onDone = onDone,
        onAddSuccess = { isAdded = true },
        onSaveError = { error -> saveError = error },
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

    saveError?.let { error ->
        HabitWidgetAddErrorDialog(
            error = error,
            onDismiss = { saveError = null },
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
    isEditing: Boolean,
    onDone: () -> Unit,
    onAddSuccess: () -> Unit,
    onSaveError: (Throwable) -> Unit,
): AsyncAction = rememberAsyncAction(
    onError = { exception ->
        AnalyticsOperator.logError(exception)
        onSaveError(exception)
    },
) {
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
