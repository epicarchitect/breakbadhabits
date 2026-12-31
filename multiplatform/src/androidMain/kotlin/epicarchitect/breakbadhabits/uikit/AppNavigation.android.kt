package epicarchitect.breakbadhabits.uikit

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.scene.Scene
import androidx.navigationevent.NavigationEvent

private const val SharedAxisTotalMs = 300
private const val SharedAxisFadeOutMs = 100
private const val SharedAxisFadeInDelayMs = 45
private val SharedAxisSlideDp = 30.dp
private val SharedAxisFadeOutSpec = tween<Float>(
    durationMillis = SharedAxisFadeOutMs,
    easing = FastOutLinearInEasing,
)
private val SharedAxisFadeInSpec = tween<Float>(
    durationMillis = SharedAxisTotalMs - SharedAxisFadeInDelayMs,
    delayMillis = SharedAxisFadeInDelayMs,
    easing = LinearOutSlowInEasing,
)

@Composable
internal actual fun rememberPushSpec(): AnimatedContentTransitionScope<Scene<NavKey>>.() -> ContentTransform {
    val slideDistancePx = with(LocalDensity.current) { SharedAxisSlideDp.roundToPx() }
    return remember(slideDistancePx) {
        sharedAxisX(slideDistancePx = slideDistancePx, reverse = false)
    }
}

@Composable
internal actual fun rememberPopSpec(): AnimatedContentTransitionScope<Scene<NavKey>>.() -> ContentTransform {
    val slideDistancePx = with(LocalDensity.current) { SharedAxisSlideDp.roundToPx() }
    return remember(slideDistancePx) {
        sharedAxisX(slideDistancePx = slideDistancePx, reverse = true)
    }
}

@Composable
internal actual fun rememberPredictivePopSpec(): PredictivePopSpec = remember {
    { swipeEdge ->
        val direction = if (swipeEdge == NavigationEvent.EDGE_RIGHT) -1 else 1
        // 1px shift only carries the transition duration; predictive visuals are driven by the scene transform.
        EnterTransition.None togetherWith slideOutHorizontally(
            animationSpec = tween(
                durationMillis = PredictiveBackAnimation.CommitDragMs,
                easing = LinearEasing,
            ),
            targetOffsetX = { direction },
        )
    }
}

internal actual fun predictiveBackCommitDelayMillis(progress: Float): Int =
    appNavPredictiveCommitDurationMs(progress = progress)

private fun sharedAxisX(
    slideDistancePx: Int,
    reverse: Boolean,
): AnimatedContentTransitionScope<Scene<NavKey>>.() -> ContentTransform {
    val incomingFrom = if (reverse) -slideDistancePx else slideDistancePx
    val outgoingTo = if (reverse) slideDistancePx else -slideDistancePx
    val slideSpec = tween<IntOffset>(
        durationMillis = SharedAxisTotalMs,
        easing = FastOutSlowInEasing,
    )
    return {
        val enter = slideInHorizontally(
            initialOffsetX = { incomingFrom },
            animationSpec = slideSpec,
        ) + fadeIn(animationSpec = SharedAxisFadeInSpec)
        val exit = slideOutHorizontally(
            targetOffsetX = { outgoingTo },
            animationSpec = slideSpec,
        ) + fadeOut(animationSpec = SharedAxisFadeOutSpec)
        enter togetherWith exit
    }
}
