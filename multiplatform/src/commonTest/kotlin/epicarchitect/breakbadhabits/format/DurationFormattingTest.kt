package epicarchitect.breakbadhabits.format

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

class DurationFormattingTest {

    @Test
    fun secondsStayVisibleWhenOnlyZeroSecondsRemain() {
        assertEquals(
            expected = "34d 4h 0s",
            actual = (34.days + 4.hours).formatted(
                accuracy = Accuracy.SECONDS,
                daysText = "d",
                hoursText = "h",
                minutesText = "m",
                secondsText = "s",
            ),
        )
        assertEquals(
            expected = "1d 0s",
            actual = (1.days).formatted(
                accuracy = Accuracy.SECONDS,
                daysText = "d",
                hoursText = "h",
                minutesText = "m",
                secondsText = "s",
            ),
        )
    }

    @Test
    fun nonZeroSecondsAreShown() {
        assertEquals(
            expected = "4h 5m 6s",
            actual = (4.hours + 5.minutes + 6.seconds).formatted(
                accuracy = Accuracy.SECONDS,
                daysText = "d",
                hoursText = "h",
                minutesText = "m",
                secondsText = "s",
            ),
        )
    }

    @Test
    fun zeroDurationIsShownAsZeroSeconds() {
        assertEquals(
            expected = "0s",
            actual = (0.seconds).formatted(
                accuracy = Accuracy.SECONDS,
                daysText = "d",
                hoursText = "h",
                minutesText = "m",
                secondsText = "s",
            ),
        )
    }

    @Test
    fun fullDurationPartsDropZeroNonMinuteUnits() {
        assertEquals(
            expected = listOf(DurationPart(amount = 0, unit = DurationPartUnit.Minutes)),
            actual = durationParts(0),
        )
        assertEquals(
            expected = listOf(DurationPart(amount = 1, unit = DurationPartUnit.Minutes)),
            actual = durationParts(1),
        )
        assertEquals(
            expected = listOf(
                DurationPart(amount = 1, unit = DurationPartUnit.Hours),
                DurationPart(amount = 1, unit = DurationPartUnit.Minutes),
            ),
            actual = durationParts(61),
        )
        assertEquals(
            expected = listOf(DurationPart(amount = 1, unit = DurationPartUnit.Days)),
            actual = durationParts(1440),
        )
        assertEquals(
            expected = listOf(
                DurationPart(amount = 1, unit = DurationPartUnit.Days),
                DurationPart(amount = 2, unit = DurationPartUnit.Minutes),
            ),
            actual = durationParts(1442),
        )
        assertEquals(
            expected = listOf(
                DurationPart(amount = 2, unit = DurationPartUnit.Days),
                DurationPart(amount = 3, unit = DurationPartUnit.Hours),
            ),
            actual = durationParts(2 * 1440 + 3 * 60),
        )
    }

    @Test
    fun negativeFullDurationIsShownAsZeroMinutes() {
        assertEquals(
            expected = listOf(DurationPart(amount = 0, unit = DurationPartUnit.Minutes)),
            actual = durationParts(-1),
        )
    }
}
