package epicarchitect.breakbadhabits.habits

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Instant

class HabitEventValidationTest {

    private val currentTime = Instant.fromEpochSeconds(1_000)

    @Test
    fun timeRangeCannotEndInFuture() {
        assertTrue(
            checkHabitEventRecordTimeRange(
                timeRange = Instant.fromEpochSeconds(900)..Instant.fromEpochSeconds(1_001),
                currentTime = currentTime,
            ),
        )
    }

    @Test
    fun timeRangeCanEndNow() {
        assertFalse(
            checkHabitEventRecordTimeRange(
                timeRange = Instant.fromEpochSeconds(900)..currentTime,
                currentTime = currentTime,
            ),
        )
    }

    @Test
    fun timeRangeCannotStartInFuture() {
        assertTrue(
            checkHabitEventRecordTimeRange(
                timeRange = Instant.fromEpochSeconds(1_001)..Instant.fromEpochSeconds(1_001),
                currentTime = currentTime,
            ),
        )
    }
}
