package epicarchitect.breakbadhabits.habits

import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import epicarchitect.breakbadhabits.database.Habit
import epicarchitect.breakbadhabits.infrastructure.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.runBlocking
import kotlin.uuid.Uuid

object HabitsStateHolder {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val habitsWithLastEventFlow = AppDatabase.habitsDao.habitsWithLastEvent()
    private val habitEventRecordsFlow = AppDatabase.habitEventRecordsDao.allRecords()

    val habitsWithLastEvent = habitsWithLastEventFlow.stateIn(
        scope = scope,
        started = SharingStarted.Eagerly,
        initialValue = runBlocking { habitsWithLastEventFlow.first() },
    )

    val habitEventRecords = habitEventRecordsFlow.stateIn(
        scope = scope,
        started = SharingStarted.Eagerly,
        initialValue = runBlocking { habitEventRecordsFlow.first() },
    )
}

@Composable
fun rememberHabit(habitId: Uuid): Habit {
    val habits = HabitsStateHolder.habitsWithLastEvent.collectAsStateWithLifecycle().value
    val habit = habits.firstOrNull { it.habit.id == habitId }?.habit
    val lastKnownHabit = remember(habitId) {
        mutableStateOf(habit ?: error("Habit $habitId not found"))
    }
    SideEffect {
        if (habit != null) lastKnownHabit.value = habit
    }
    return habit ?: lastKnownHabit.value
}
