package epicarchitect.breakbadhabits.screens.habits.details

import epicarchitect.breakbadhabits.uikit.histogramStats
import kotlin.test.Test
import kotlin.test.assertEquals

class HistogramStatsTest {

    @Test
    fun findsFirstMaximumAndAverage() {
        val stats = histogramStats(listOf(1f, 4f, 2f, 4f))

        assertEquals(expected = 4f, actual = stats.maxValue)
        assertEquals(expected = 1, actual = stats.recordIndex)
        assertEquals(expected = 2.75, actual = stats.average, absoluteTolerance = 0.0001)
    }
}
