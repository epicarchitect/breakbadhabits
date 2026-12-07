package epicarchitect.breakbadhabits.settings

import kotlin.test.Test
import kotlin.test.assertEquals

class HabitOrderingTest {

    @Test
    fun usesSavedOrderAndKeepsUnknownItemsAtEnd() {
        assertEquals(
            expected = listOf("c", "a", "b"),
            actual = listOf("a", "b", "c").orderedBy(
                habitOrder = listOf("c", "a"),
                id = { it },
            ),
        )
    }

    @Test
    fun emptyOrderKeepsOriginalOrder() {
        assertEquals(
            expected = listOf("a", "b", "c"),
            actual = listOf("a", "b", "c").orderedBy(
                habitOrder = emptyList(),
                id = { it },
            ),
        )
    }
}
