package epicarchitect.breakbadhabits.uikit

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.navigationevent.NavigationEvent

internal object PredictiveBackAnimation {
    const val BaseMs = 180
    const val SlideMs = BaseMs
    const val CancelSpringDamping = 0.88f
    const val CancelSpringStiffness = 600f
    const val CancelScaleVisibilityThreshold = 0.001f
    const val CancelTranslationVisibilityThreshold = 0.5f
    const val CommitDragMs = BaseMs * 3 / 2
    const val ScaleReduction = 0.25f
    const val EdgeGapDp = 15
    const val ExitSlideFraction = 0.85f
    const val FadeHoldFraction = 0.7f
    const val FollowFactor = 0.25f
    const val FollowCapPx = 240f

    val cancelScaleSpring: SpringSpec<Float> = spring(
        dampingRatio = CancelSpringDamping,
        stiffness = CancelSpringStiffness,
        visibilityThreshold = CancelScaleVisibilityThreshold,
    )
    val cancelTranslationSpring: SpringSpec<Float> = spring(
        dampingRatio = CancelSpringDamping,
        stiffness = CancelSpringStiffness,
        visibilityThreshold = CancelTranslationVisibilityThreshold,
    )
}

internal fun resolvePredictiveBackCommitDurationMs(
    progress: Float,
    transitionTotalDurationMs: Int,
    maxCommitDurationMs: Int,
): Int {
    val clampedProgress = progress.coerceIn(minimumValue = 0f, maximumValue = 1f)
    val totalMs = transitionTotalDurationMs.coerceAtLeast(minimumValue = 0)
    val remainingMs = ((1f - clampedProgress) * totalMs).toInt()
    return remainingMs.coerceIn(
        minimumValue = 0,
        maximumValue = maxCommitDurationMs.coerceAtLeast(minimumValue = 0),
    )
}

internal fun appNavPredictiveCommitDurationMs(progress: Float): Int = resolvePredictiveBackCommitDurationMs(
    progress = 1f - progress,
    transitionTotalDurationMs = PredictiveBackAnimation.CommitDragMs,
    maxCommitDurationMs = PredictiveBackAnimation.SlideMs,
)

internal fun appNavPredictiveScale(progress: Float): Float =
    1f - PredictiveBackAnimation.ScaleReduction * progress.coerceIn(
        minimumValue = 0f,
        maximumValue = 1f,
    )

internal fun appNavPredictiveFollowPx(
    progress: Float,
    widthPx: Float,
    edgeGapPx: Float,
): Float {
    val clampedProgress = progress.coerceIn(minimumValue = 0f, maximumValue = 1f)
    val scaledWidth = widthPx * appNavPredictiveScale(progress = clampedProgress)
    val maxFollow = ((widthPx - scaledWidth) / 2f - edgeGapPx).coerceAtLeast(minimumValue = 0f)
    val follow = minOf(
        a = clampedProgress * widthPx * PredictiveBackAnimation.FollowFactor,
        b = PredictiveBackAnimation.FollowCapPx,
    )
    return minOf(a = follow, b = maxFollow)
}

internal fun appNavPredictivePopTransition(swipeEdge: Int): ContentTransform {
    val direction = if (swipeEdge == NavigationEvent.EDGE_RIGHT) -1 else 1
    // 1px shift only carries the transition duration; predictive visuals are driven in AppNavScene.
    return EnterTransition.None togetherWith slideOutHorizontally(
        animationSpec = tween(
            durationMillis = PredictiveBackAnimation.CommitDragMs,
            easing = LinearEasing,
        ),
        targetOffsetX = { direction },
    )
}
