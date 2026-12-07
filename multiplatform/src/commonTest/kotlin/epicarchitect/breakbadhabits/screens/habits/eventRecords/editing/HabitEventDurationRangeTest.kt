package epicarchitect.breakbadhabits.screens.habits.eventRecords.editing

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

class HabitEventDurationRangeTest {

    private val start = Instant.fromEpochSeconds(1_000_000)

    @Test
    fun durationIsAvailableWhenStartIsAtLeastTenMinutesAgo() {
        val now = start + 30.minutes

        assertEquals(expected = true, actual = isDurationAvailable(start = now - 10.minutes, now = now))
        assertEquals(expected = true, actual = isDurationAvailable(start = now - 11.minutes, now = now))
        assertEquals(expected = false, actual = isDurationAvailable(start = now - 9.minutes, now = now))
        assertEquals(expected = false, actual = isDurationAvailable(start = now, now = now))
    }

    @Test
    fun durationEndIsStartPlusDurationAndStartNeverShifts() {
        val duration = 30.minutes
        val now = start + 5.minutes

        val range = durationRange(start = start, duration = duration)

        assertEquals(expected = start, actual = range.start)
        assertEquals(expected = start + duration, actual = range.endInclusive)
        assertEquals(expected = true, actual = range.endInclusive > now)
    }

    @Test
    fun customDurationRejectsZero() {
        assertEquals(
            expected = CustomDurationValidation.Zero,
            actual = validateCustomDuration(start = start, durationMinutes = 0, now = start + 1.hours),
        )
        assertEquals(
            expected = CustomDurationValidation.Zero,
            actual = validateCustomDuration(start = start, durationMinutes = -1, now = start + 1.hours),
        )
    }

    @Test
    fun customDurationRejectsEndInFuture() {
        assertEquals(
            expected = CustomDurationValidation.Future,
            actual = validateCustomDuration(start = start, durationMinutes = 30, now = start + 29.minutes),
        )
    }

    @Test
    fun customDurationAllowsEndExactlyNow() {
        val range = (
            validateCustomDuration(
                start = start,
                durationMinutes = 30,
                now = start + 30.minutes,
            ) as CustomDurationValidation.Valid
            ).range

        assertEquals(expected = start, actual = range.start)
        assertEquals(expected = start + 30.minutes, actual = range.endInclusive)
    }

    @Test
    fun customDurationSupportsDaysHoursAndMinutes() {
        val durationMinutes = 1 * 1440 + 2 * 60 + 3
        val result = validateCustomDuration(
            start = start,
            durationMinutes = durationMinutes,
            now = start + durationMinutes.minutes,
        ) as CustomDurationValidation.Valid

        assertEquals(expected = start, actual = result.range.start)
        assertEquals(expected = start + durationMinutes.minutes, actual = result.range.endInclusive)
    }
}
