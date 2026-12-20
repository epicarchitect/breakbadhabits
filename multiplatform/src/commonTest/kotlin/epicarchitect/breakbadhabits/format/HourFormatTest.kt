package epicarchitect.breakbadhabits.format

import kotlin.test.Test
import kotlin.test.assertEquals

class HourFormatTest {

    @Test
    fun amPmMarkerMeans12HourFormat() {
        assertEquals(
            expected = false,
            actual = hourFormatUses24Hour(hourFormat = "h:mm a"),
        )
        assertEquals(
            expected = false,
            actual = hourFormatUses24Hour(hourFormat = "a h:mm"),
        )
    }

    @Test
    fun formatWithoutAmPmMarkerMeans24HourFormat() {
        assertEquals(
            expected = true,
            actual = hourFormatUses24Hour(hourFormat = "H:mm"),
        )
        assertEquals(
            expected = true,
            actual = hourFormatUses24Hour(hourFormat = "HH:mm"),
        )
        assertEquals(
            expected = true,
            actual = hourFormatUses24Hour(hourFormat = null),
        )
    }
}
