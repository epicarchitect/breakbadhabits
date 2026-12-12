package epicarchitect.breakbadhabits.datetime

import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class LocalDateRangesTest {

    @Test
    fun expandsRangesIntoDates() {
        val ranges = listOf(
            LocalDate(year = 2026, month = 1, day = 1)..LocalDate(year = 2026, month = 1, day = 3),
            LocalDate(year = 2026, month = 1, day = 3)..LocalDate(year = 2026, month = 1, day = 4),
        )

        assertEquals(
            expected = setOf(
                LocalDate(year = 2026, month = 1, day = 1),
                LocalDate(year = 2026, month = 1, day = 2),
                LocalDate(year = 2026, month = 1, day = 3),
                LocalDate(year = 2026, month = 1, day = 4),
            ),
            actual = ranges.toDateSet(),
        )
    }
}
