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

        assertEquals(true, isDurationAvailable(now - 10.minutes, now))
        assertEquals(true, isDurationAvailable(now - 11.minutes, now))
        assertEquals(false, isDurationAvailable(now - 9.minutes, now))
        assertEquals(false, isDurationAvailable(now, now))
    }

    @Test
    fun durationEndIsStartPlusDurationAndStartNeverShifts() {
        val duration = 30.minutes
        val now = start + 5.minutes

        val range = durationRange(start, duration)

        assertEquals(start, range.start)
        assertEquals(start + duration, range.endInclusive)
        assertEquals(true, range.endInclusive > now)
    }

    @Test
    fun customDurationRejectsZero() {
        assertEquals(
            CustomDurationValidation.Zero,
            validateCustomDuration(start, durationMinutes = 0, now = start + 1.hours),
        )
        assertEquals(
            CustomDurationValidation.Zero,
            validateCustomDuration(start, durationMinutes = -1, now = start + 1.hours),
        )
    }

    @Test
    fun customDurationRejectsEndInFuture() {
        assertEquals(
            CustomDurationValidation.Future,
            validateCustomDuration(start, durationMinutes = 30, now = start + 29.minutes),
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

        assertEquals(start, range.start)
        assertEquals(start + 30.minutes, range.endInclusive)
    }

    @Test
    fun customDurationSupportsDaysHoursAndMinutes() {
        val durationMinutes = 1 * 1440 + 2 * 60 + 3
        val result = validateCustomDuration(
            start = start,
            durationMinutes = durationMinutes,
            now = start + durationMinutes.minutes,
        ) as CustomDurationValidation.Valid

        assertEquals(start, result.range.start)
        assertEquals(start + durationMinutes.minutes, result.range.endInclusive)
    }
}
