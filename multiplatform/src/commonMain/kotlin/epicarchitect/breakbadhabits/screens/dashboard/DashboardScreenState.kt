package epicarchitect.breakbadhabits.screens.dashboard

import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import epicarchitect.breakbadhabits.database.HabitWithLastEvent
import epicarchitect.breakbadhabits.infrastructure.AppDatabase
import epicarchitect.breakbadhabits.settings.orderedBy
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

@Stable
class DashboardScreenState(
    initialHabits: List<HabitWithLastEvent>,
    private val coroutineScope: CoroutineScope,
    private val hapticFeedback: HapticFeedback,
    private val saveOrder: (List<String>) -> Unit,
) {
    var habits by mutableStateOf(initialHabits)
        private set
    private var keys = initialHabits.map { it.habit.id.toString() }
    private var orderBeforeDrag by mutableStateOf(initialHabits)
    var suppressClick by mutableStateOf(false)
        private set

    fun update(habits: List<HabitWithLastEvent>) {
        this.habits = habits
        keys = habits.map { it.habit.id.toString() }
        orderBeforeDrag = habits
    }

    fun move(
        fromKey: Any?,
        toKey: Any?,
    ) {
        val fromIndex = keys.indexOfFirst { it == fromKey }
        val toIndex = keys.indexOfFirst { it == toKey }
        if (fromIndex >= 0 && toIndex >= 0) {
            habits = habits.toMutableList().apply {
                add(index = toIndex, element = removeAt(fromIndex))
            }
            keys = keys.toMutableList().apply {
                add(index = toIndex, element = removeAt(fromIndex))
            }
        }
    }

    fun onDragStarted() {
        suppressClick = true
        orderBeforeDrag = habits
        hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
    }

    fun onDragStopped() {
        val newOrder = habits.map { it.habit.id.toString() }
        if (newOrder != orderBeforeDrag.map { it.habit.id.toString() }) {
            saveOrder(newOrder)
        }
        coroutineScope.launch {
            delay(150.milliseconds)
            suppressClick = false
        }
    }
}

@Composable
fun rememberDashboardScreenState(): DashboardScreenState? {
    val habits = remember {
        AppDatabase.habitsDao.habitsWithLastEvent()
    }.collectAsState(null).value
    val settings = remember {
        AppDatabase.appSettingsDao.appSettings()
    }.collectAsState(null).value
    if (habits == null || settings == null) return null

    val hapticFeedback = LocalHapticFeedback.current
    val orderedHabits = remember(habits, settings.habitOrder) {
        habits.orderedBy(settings.habitOrder) { it.habit.id.toString() }
    }
    val coroutineScope = rememberCoroutineScope()
    val latestSettings = rememberUpdatedState(settings)
    val state = remember(coroutineScope, hapticFeedback) {
        DashboardScreenState(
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
