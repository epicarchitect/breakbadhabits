package epicarchitect.breakbadhabits.math.ranges

import kotlin.test.Test
import kotlin.test.assertEquals

class MergeOverlappingRangesTest {

    @Test
    fun emptyInput() {
        assertEquals(
            expected = emptyList(),
            actual = emptyList<IntRange>().mergedByOverlappingRanges(),
        )
    }

    @Test
    fun singleRange() {
        assertEquals(
            expected = listOf(1..3),
            actual = listOf(1..3).mergedByOverlappingRanges(),
        )
    }

    @Test
    fun mergesOverlappingRanges() {
        assertEquals(
            expected = listOf(1 to 6, 7 to 10),
            actual = listOf(1..3, 3..6, 8..10, 7..9).mergedByOverlappingRanges().bounds(),
        )
    }

    @Test
    fun keepsAdjacentRangesSeparate() {
        assertEquals(
            expected = listOf(1 to 3, 4 to 6),
            actual = listOf(1..3, 4..6).mergedByOverlappingRanges().bounds(),
        )
    }

    @Test
    fun keepsSeparatedRanges() {
        assertEquals(
            expected = listOf(1 to 2, 5 to 6),
            actual = listOf(1..2, 5..6).mergedByOverlappingRanges().bounds(),
        )
    }

    @Test
    fun handlesNestedRanges() {
        assertEquals(
            expected = listOf(1 to 10),
            actual = listOf(1..10, 2..3, 4..8).mergedByOverlappingRanges().bounds(),
        )
    }

    @Test
    fun handlesDescendingRanges() {
        assertEquals(
            expected = listOf(1 to 6),
            actual = listOf(
                IntRange(start = 6, endInclusive = 1),
                IntRange(start = 3, endInclusive = 2),
            ).mergedByOverlappingRanges().bounds(),
        )
    }

    private fun List<ClosedRange<Int>>.bounds() = map { it.start to it.endInclusive }
}
