package epicarchitect.breakbadhabits.uikit

import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class RoundedCornerBottomClearanceTest {

    @Test
    fun noClearanceNeededWhenCornerRadiusFitsHorizontalPadding() {
        assertEquals(
            expected = 0.dp,
            actual = roundedCornerBottomClearance(cornerRadius = 16.dp, horizontalPadding = 16.dp),
        )
        assertEquals(
            expected = 0.dp,
            actual = roundedCornerBottomClearance(cornerRadius = 8.dp, horizontalPadding = 16.dp),
        )
    }

    @Test
    fun clearanceMatchesRoundedCornerGeometry() {
        assertEquals(
            expected = 8.dp,
            actual = roundedCornerBottomClearance(cornerRadius = 40.dp, horizontalPadding = 16.dp),
        )
    }

    @Test
    fun noClearanceNeededWhenContentMarginExceedsCornerRadius() {
        assertEquals(
            expected = 0.dp,
            actual = roundedCornerBottomClearance(cornerRadius = 60.dp, horizontalPadding = 173.dp),
        )
    }

    @Test
    fun biggerCornerRadiusNeedsBiggerClearance() {
        val smallCorner = roundedCornerBottomClearance(cornerRadius = 40.dp, horizontalPadding = 16.dp)
        val bigCorner = roundedCornerBottomClearance(cornerRadius = 60.dp, horizontalPadding = 16.dp)

        assertTrue(actual = bigCorner > smallCorner)
    }
}
