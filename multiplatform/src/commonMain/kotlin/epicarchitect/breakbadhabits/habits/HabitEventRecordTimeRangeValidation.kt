package epicarchitect.breakbadhabits.habits

import kotlin.time.Instant

fun checkHabitEventRecordTimeRange(
    timeRange: ClosedRange<Instant>,
    currentTime: Instant,
): Boolean = currentTime < timeRange.start || currentTime < timeRange.endInclusive
