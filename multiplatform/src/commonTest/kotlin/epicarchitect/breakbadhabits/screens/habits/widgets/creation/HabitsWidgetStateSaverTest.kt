package epicarchitect.breakbadhabits.screens.habits.widgets.creation

import androidx.compose.runtime.saveable.SaverScope
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.uuid.Uuid

class HabitsWidgetStateSaverTest {

    private val scope = object : SaverScope {
        override fun canBeSaved(value: Any) = true
    }

    @Test
    fun restoresSelectedHabitIds() {
        val ids = setOf(Uuid.random(), Uuid.random())

        val saved = with(HabitIdSetSaver) { scope.save(ids) }

        assertEquals(ids, HabitIdSetSaver.restore(assertNotNull(saved)))
    }

    @Test
    fun restoresPinnedHabitIdsInOrder() {
        val ids = listOf(Uuid.random(), Uuid.random())

        val saved = with(HabitIdListSaver) { scope.save(ids) }

        assertEquals(ids, HabitIdListSaver.restore(assertNotNull(saved)))
    }
}
