package epicarchitect.breakbadhabits.datetime

import kotlinx.datetime.Month
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

class MonthOfYearTest {

    @Test
    fun addMonthsCrossesYearBoundary() {
        assertEquals(
            expected = MonthOfYear(year = 2026, month = Month.JANUARY),
            actual = MonthOfYear(year = 2025, month = Month.DECEMBER).addMonths(1),
        )
        assertEquals(
            expected = MonthOfYear(year = 2024, month = Month.DECEMBER),
            actual = MonthOfYear(year = 2026, month = Month.JANUARY).addMonths(-13),
        )
    }

    @Test
    fun countsMonthsStrictlyBetweenRange() {
        assertEquals(
            expected = 2,
            actual = (MonthOfYear(year = 2025, month = Month.JANUARY)..MonthOfYear(year = 2025, month = Month.APRIL))
                .countMountsBetween(),
        )
        val startMonth = MonthOfYear(year = 2025, month = Month.DECEMBER)
        val endMonth = MonthOfYear(year = 2026, month = Month.FEBRUARY)
        assertEquals(
            expected = 1,
            actual = (startMonth..endMonth).countMountsBetween(),
        )
        assertEquals(
            expected = 0,
            actual = (MonthOfYear(year = 2025, month = Month.JANUARY)..MonthOfYear(year = 2025, month = Month.JANUARY))
                .countMountsBetween(),
        )
    }

    @Test
    fun monthsBetweenRespectsRangeDirection() {
        val ascending = MonthOfYear(year = 2025, month = Month.JANUARY)..MonthOfYear(year = 2025, month = Month.APRIL)
        val descending = MonthOfYear(year = 2025, month = Month.APRIL)..MonthOfYear(year = 2025, month = Month.JANUARY)

        assertEquals(
            expected = listOf(
                MonthOfYear(year = 2025, month = Month.FEBRUARY),
                MonthOfYear(year = 2025, month = Month.MARCH),
            ),
            actual = ascending.mountsBetween(),
        )
        assertEquals(
            expected = listOf(
                MonthOfYear(year = 2025, month = Month.MARCH),
                MonthOfYear(year = 2025, month = Month.FEBRUARY),
            ),
            actual = descending.mountsBetween(),
        )
    }

    @Test
    fun instantUsesProvidedTimeZone() {
        assertEquals(
            expected = MonthOfYear(year = 1970, month = Month.JANUARY),
            actual = Instant.fromEpochSeconds(0).monthOfYear(TimeZone.UTC),
        )
    }
}
