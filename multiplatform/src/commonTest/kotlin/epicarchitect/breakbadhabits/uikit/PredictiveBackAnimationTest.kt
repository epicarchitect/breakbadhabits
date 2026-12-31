package epicarchitect.breakbadhabits.uikit

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PredictiveBackAnimationTest {

    @Test
    fun commitDurationUsesRemainingDragTimeCappedBySlideMs() {
        assertEquals(
            expected = 180,
            actual = resolvePredictiveBackCommitDurationMs(
                progress = 0f,
                transitionTotalDurationMs = PredictiveBackAnimation.CommitDragMs,
                maxCommitDurationMs = PredictiveBackAnimation.SlideMs,
            ),
        )
        assertEquals(
            expected = 180,
            actual = resolvePredictiveBackCommitDurationMs(
                progress = 0.2f,
                transitionTotalDurationMs = PredictiveBackAnimation.CommitDragMs,
                maxCommitDurationMs = PredictiveBackAnimation.SlideMs,
            ),
        )
        assertEquals(
            expected = 135,
            actual = resolvePredictiveBackCommitDurationMs(
                progress = 0.5f,
                transitionTotalDurationMs = PredictiveBackAnimation.CommitDragMs,
                maxCommitDurationMs = PredictiveBackAnimation.SlideMs,
            ),
        )
        assertEquals(
            expected = 0,
            actual = resolvePredictiveBackCommitDurationMs(
                progress = 1f,
                transitionTotalDurationMs = PredictiveBackAnimation.CommitDragMs,
                maxCommitDurationMs = PredictiveBackAnimation.SlideMs,
            ),
        )
    }

    @Test
    fun commitDurationNeverDropsToZeroAtHighProgress() {
        assertEquals(expected = 0, actual = appNavPredictiveCommitDurationMs(progress = 0f))
        assertEquals(expected = 135, actual = appNavPredictiveCommitDurationMs(progress = 0.5f))
        assertEquals(expected = 180, actual = appNavPredictiveCommitDurationMs(progress = 1f))
    }

    @Test
    fun holdScaleAndFollowKeepScaledScreenInsideEdgeGap() {
        assertEquals(expected = 1f, actual = appNavPredictiveScale(progress = 0f))
        assertEquals(expected = 0.75f, actual = appNavPredictiveScale(progress = 1f))

        val widthPx = 1080f
        val edgeGapPx = 39.375f
        val fullProgressFollow = appNavPredictiveFollowPx(
            progress = 1f,
            widthPx = widthPx,
            edgeGapPx = edgeGapPx,
        )
        val scaledMargin = widthPx * PredictiveBackAnimation.ScaleReduction / 2f
        assertTrue(actual = fullProgressFollow <= scaledMargin - edgeGapPx)

        assertEquals(
            expected = 0f,
            actual = appNavPredictiveFollowPx(
                progress = 0f,
                widthPx = widthPx,
                edgeGapPx = edgeGapPx,
            ),
        )
    }
}
