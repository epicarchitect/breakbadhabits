package epicarchitect.breakbadhabits.habits

import kotlin.test.Test
import kotlin.test.assertEquals

class HabitIconsTest {

    @Test
    fun idsAreUnique() {
        assertEquals(
            expected = HabitIcons.items.size,
            actual = HabitIcons.items.map { it.id }.toSet().size,
        )
    }

    @Test
    fun idsAreSorted() {
        assertEquals(
            expected = HabitIcons.items.map { it.id }.sorted(),
            actual = HabitIcons.items.map { it.id },
        )
    }

    @Test
    fun imageVectorsAreUnique() {
        assertEquals(
            expected = HabitIcons.items.size,
            actual = HabitIcons.items.map { it.imageVector.name }.toSet().size,
        )
    }

    @Test
    fun defaultIconIsFirst() {
        assertEquals(expected = HabitIcons.DefaultIconId, actual = HabitIcons.items.first().id)
    }

    @Test
    fun knownIdReturnsMatchingIcon() {
        assertEquals(expected = 0, actual = HabitIcons.getById(0).id)
        assertEquals(expected = 1, actual = HabitIcons.getById(1).id)
        assertEquals(expected = HabitIcons.items.last().id, actual = HabitIcons.getById(HabitIcons.items.last().id).id)
    }

    @Test
    fun unknownIdFallsBackToFirstIcon() {
        assertEquals(expected = HabitIcons.items.first().id, actual = HabitIcons.getById(-1).id)
        assertEquals(expected = HabitIcons.items.first().id, actual = HabitIcons.getById(999).id)
    }
}
