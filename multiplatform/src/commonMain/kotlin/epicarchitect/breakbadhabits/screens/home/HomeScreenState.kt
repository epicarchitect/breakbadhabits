package epicarchitect.breakbadhabits.screens.home

import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import epicarchitect.breakbadhabits.database.HabitWithLastEvent
import epicarchitect.breakbadhabits.habits.HabitsStateHolder
import epicarchitect.breakbadhabits.infrastructure.AppDatabase
import epicarchitect.breakbadhabits.settings.AppSettingsStateHolder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

private val ClickSuppressionDuration = 150.milliseconds

@Stable
class HomeScreenState(
    initialHabits: List<HabitWithLastEvent>,
    private val coroutineScope: CoroutineScope,
    private val hapticFeedback: HapticFeedback,
    private val saveOrder: (List<String>) -> Unit,
) {
    var habits by mutableStateOf(initialHabits)
        private set
    private var orderBeforeDrag = initialHabits.map { it.habit.id.toString() }
    private var isDragging = false
    private var suppressClickResetJob: Job? = null
    var suppressClick: Boolean = false
        private set

    fun update(habits: List<HabitWithLastEvent>) {
        if (isDragging) return
        this.habits = habits
        orderBeforeDrag = habits.map { it.habit.id.toString() }
    }

    fun move(
        fromKey: Any?,
        toKey: Any?,
    ) {
        val fromIndex = habits.indexOfFirst { it.habit.id.toString() == fromKey }
        val toIndex = habits.indexOfFirst { it.habit.id.toString() == toKey }
        if (fromIndex >= 0 && toIndex >= 0) {
            habits = habits.toMutableList().apply {
                add(index = toIndex, element = removeAt(fromIndex))
            }
        }
    }

    fun onDragStarted() {
        suppressClickResetJob?.cancel()
        suppressClick = true
        isDragging = true
        orderBeforeDrag = habits.map { it.habit.id.toString() }
        hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
    }

    fun onDragStopped() {
        isDragging = false
        val newOrder = habits.map { it.habit.id.toString() }
        if (newOrder != orderBeforeDrag) {
            saveOrder(newOrder)
        }
        suppressClickResetJob?.cancel()
        suppressClickResetJob = coroutineScope.launch {
            delay(ClickSuppressionDuration)
            suppressClick = false
        }
    }
}

@Composable
fun rememberHomeScreenState(): HomeScreenState {
    val habits = HabitsStateHolder.habitsWithLastEvent.collectAsStateWithLifecycle().value
    val settings = AppSettingsStateHolder.appSettings.collectAsStateWithLifecycle().value

    val hapticFeedback = LocalHapticFeedback.current
    val orderedHabits = remember(habits, settings.habitOrder) {
        val positions = settings.habitOrder
            .mapIndexed { index, habitId -> habitId to index }
            .toMap()
        habits.sortedBy { positions[it.habit.id.toString()] ?: Int.MAX_VALUE }
    }
    val coroutineScope = rememberCoroutineScope()
    val latestSettings = rememberUpdatedState(settings)
    val state = remember(coroutineScope, hapticFeedback) {
        HomeScreenState(
            initialHabits = orderedHabits,
            coroutineScope = coroutineScope,
            hapticFeedback = hapticFeedback,
            saveOrder = { newOrder ->
                coroutineScope.launch {
                    AppDatabase.appSettingsDao.save(
                        latestSettings.value.copy(habitOrder = newOrder),
                    )
                }
            },
        )
    }
    SideEffect(orderedHabits) {
        state.update(orderedHabits)
    }
    return state
}
