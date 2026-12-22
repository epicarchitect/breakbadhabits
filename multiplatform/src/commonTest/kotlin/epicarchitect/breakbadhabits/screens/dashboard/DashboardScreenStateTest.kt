package epicarchitect.breakbadhabits.screens.dashboard

import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import epicarchitect.breakbadhabits.database.Habit
import epicarchitect.breakbadhabits.database.HabitWithLastEvent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.uuid.Uuid

class DashboardScreenStateTest {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
    private val hapticFeedback = object : HapticFeedback {
        override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) = Unit
    }

    @Test
    fun updateDuringDragKeepsLocalOrderAndBaseline() {
        val first = habit("first")
        val second = habit("second")
        val third = habit("third")
        var savedOrder: List<String>? = null
        val state = DashboardScreenState(
            initialHabits = listOf(first, second, third),
            coroutineScope = scope,
            hapticFeedback = hapticFeedback,
            saveOrder = { savedOrder = it },
        )

        state.onDragStarted()
        state.move(
            fromKey = first.habit.id.toString(),
            toKey = third.habit.id.toString(),
        )
        state.update(
            habits = listOf(
                first.copy(habit = first.habit.copy(name = "first updated")),
                second,
                third,
            ),
        )

        assertEquals(
            expected = listOf(second.habit.id.toString(), third.habit.id.toString(), first.habit.id.toString()),
            actual = state.habits.map { it.habit.id.toString() },
        )
        assertEquals(expected = "first", actual = state.habits.last().habit.name)

        state.onDragStopped()

        assertEquals(
            expected = listOf(second.habit.id.toString(), third.habit.id.toString(), first.habit.id.toString()),
            actual = savedOrder,
        )
        scope.cancel()
    }

    private fun habit(name: String) = HabitWithLastEvent(
        habit = Habit(
            id = Uuid.random(),
            name = name,
            iconId = 0,
        ),
        lastEventEndTime = null,
    )
}
