package epicarchitect.breakbadhabits.habits

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Instant

class HabitEventValidationTest {

    private val currentTime = Instant.fromEpochSeconds(1_000)

    @Test
    fun timeRangeCannotEndInFuture() {
        assertEquals(
            expected = HabitEventRecordTimeRangeError.BiggestThenCurrentTime,
            actual = checkHabitEventRecordTimeRange(
                timeRange = Instant.fromEpochSeconds(900)..Instant.fromEpochSeconds(1_001),
                currentTime = currentTime,
            ),
        )
    }

    @Test
    fun timeRangeCanEndNow() {
        assertNull(
            checkHabitEventRecordTimeRange(
                timeRange = Instant.fromEpochSeconds(900)..currentTime,
                currentTime = currentTime,
            ),
        )
    }

    @Test
    fun timeRangeCannotStartInFuture() {
        assertEquals(
            expected = HabitEventRecordTimeRangeError.BiggestThenCurrentTime,
            actual = checkHabitEventRecordTimeRange(
                timeRange = Instant.fromEpochSeconds(1_001)..Instant.fromEpochSeconds(1_001),
                currentTime = currentTime,
            ),
        )
    }
}
