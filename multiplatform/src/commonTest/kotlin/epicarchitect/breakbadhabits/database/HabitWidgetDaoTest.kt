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

class HabitWidgetDaoTest {

    private val firstHabitId = Uuid.random()
    private val secondHabitId = Uuid.random()

    @Test
    fun newWidgetIsSavedWithConstructorId() {
        val dao = FakeHabitWidgetDao()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)

        scope.launch {
            dao.saveWidget(
                systemId = 10,
                habitIds = listOf(firstHabitId),
            )
        }

        assertEquals(
            expected = HabitWidget(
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
        val dao = FakeHabitWidgetDao()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        dao.seed(
            HabitWidget(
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
            expected = HabitWidget(
                id = 5,
                systemId = 10,
                habitIds = listOf(firstHabitId, secondHabitId),
            ),
            actual = dao.savedWidget(systemId = 10),
        )
        scope.cancel()
    }
}

private class FakeHabitWidgetDao : HabitWidgetDao {
    private val widgets = mutableMapOf<Int, HabitWidget>()
    private var nextId = 1

    fun seed(widget: HabitWidget) {
        widgets[widget.systemId] = widget
        nextId = maxOf(nextId, widget.id + 1)
    }

    fun savedWidget(systemId: Int): HabitWidget? = widgets[systemId]

    override fun habitWidgets(): Flow<List<HabitWidget>> = flowOf(widgets.values.toList())

    override suspend fun widgetBySystemId(systemId: Int): HabitWidget? = widgets[systemId]

    override suspend fun save(widget: HabitWidget) {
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
