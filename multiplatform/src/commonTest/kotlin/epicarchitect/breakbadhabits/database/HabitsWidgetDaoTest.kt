package epicarchitect.breakbadhabits.database

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.uuid.Uuid

class HabitsWidgetDaoTest {

    private val firstHabitId = Uuid.random()
    private val secondHabitId = Uuid.random()

    @Test
    fun newWidgetIsSavedWithConstructorId() {
        val dao = FakeHabitsWidgetDao()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)

        scope.launch {
            dao.saveWidget(
                systemId = 10,
                habitIds = listOf(firstHabitId),
            )
        }

        assertEquals(
            expected = HabitsWidget(
                id = 1,
                systemId = 10,
                habitIds = listOf(firstHabitId),
            ),
            actual = dao.savedWidget(systemId = 10),
        )
        scope.cancel()
    }

    @Test
    fun existingWidgetKeepsItsIdAndUpdatesHabits() {
        val dao = FakeHabitsWidgetDao()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        dao.seed(
            HabitsWidget(
                id = 5,
                systemId = 10,
                habitIds = listOf(firstHabitId),
            ),
        )

        scope.launch {
            dao.saveWidget(
                systemId = 10,
                habitIds = listOf(firstHabitId, secondHabitId),
            )
        }

        assertEquals(
            expected = HabitsWidget(
                id = 5,
                systemId = 10,
                habitIds = listOf(firstHabitId, secondHabitId),
            ),
            actual = dao.savedWidget(systemId = 10),
        )
        scope.cancel()
    }
}

private class FakeHabitsWidgetDao : HabitsWidgetDao {
    private val widgets = mutableMapOf<Int, HabitsWidget>()
    private var nextId = 1

    fun seed(widget: HabitsWidget) {
        widgets[widget.systemId] = widget
        nextId = maxOf(nextId, widget.id + 1)
    }

    fun savedWidget(systemId: Int): HabitsWidget? = widgets[systemId]

    override fun habitsWidgets(): Flow<List<HabitsWidget>> = flowOf(widgets.values.toList())

    override suspend fun widgetBySystemId(systemId: Int): HabitsWidget? = widgets[systemId]

    override suspend fun save(widget: HabitsWidget) {
        val id = if (widget.id == 0) nextId++ else widget.id
        widgets[widget.systemId] = widget.copy(id = id)
    }

    override suspend fun deleteBySystemId(systemId: Int) {
        widgets.remove(systemId)
    }

    override suspend fun deleteAll() {
        widgets.clear()
    }
}
