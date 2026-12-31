package epicarchitect.breakbadhabits.uikit

import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring

internal object PredictiveBackAnimation {
    const val BaseMs = 180
    const val SlideMs = BaseMs
    const val CancelSpringDamping = 0.88f
    const val CancelSpringStiffness = 600f
    const val CancelScaleVisibilityThreshold = 0.001f
    const val CancelTranslationVisibilityThreshold = 0.5f
    const val CommitDragMs = BaseMs * 3 / 2
    const val NavEnterSlideDp = 30
    const val NavEnterMs = 300
    const val NavExitFadeMs = 100
    const val PredictiveSeekMs = CommitDragMs * 2
    const val ScaleReduction = 0.10f
    const val ExitSlideFraction = 0.85f
    const val FadeHoldFraction = 0.7f
    const val FollowFactor = 0.028f
    const val DownShiftDp = 10
    const val ScrimAlpha = 0.38f
    const val CardCornerRadiusDp = 28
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
): Float = minOf(
    a = progress.coerceIn(minimumValue = 0f, maximumValue = 1f) *
        widthPx *
        PredictiveBackAnimation.FollowFactor,
    b = PredictiveBackAnimation.FollowCapPx,
)

internal expect fun predictiveBackCommitDelayMillis(progress: Float): Int
