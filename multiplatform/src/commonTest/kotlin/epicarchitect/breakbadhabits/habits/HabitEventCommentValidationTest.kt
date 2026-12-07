package epicarchitect.breakbadhabits.habits

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class HabitEventCommentValidationTest {

    @Test
    fun emptyCommentIsValid() {
        assertNull(checkHabitEventComment(comment = "", maxLength = 10))
    }

    @Test
    fun commentAtLimitIsValid() {
        assertNull(checkHabitEventComment(comment = "1234567890", maxLength = 10))
    }

    @Test
    fun commentOverLimitIsRejected() {
        assertEquals(
            expected = HabitEventCommentError.TooLong(10),
            actual = checkHabitEventComment(comment = "12345678901", maxLength = 10),
        )
    }

    @Test
    fun hugeCommentIsNotKeptInStateAndLimitedValueIsValid() {
        val hugeComment = "x".repeat(10_000_000)
        val maxLength = 1_000
        val limitedComment = limitHabitEventComment(comment = hugeComment, maxLength = maxLength)

        assertEquals(expected = maxLength, actual = limitedComment.length)
        assertNull(checkHabitEventComment(comment = limitedComment, maxLength = maxLength))
    }

    @Test
    fun sourceValueOverLimitStillReportsTooLong() {
        assertEquals(
            expected = HabitEventCommentError.TooLong(1_000),
            actual = checkHabitEventComment(comment = "x".repeat(1_001), maxLength = 1_000),
        )
    }
}
