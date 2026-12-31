package epicarchitect.breakbadhabits.uikit

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.scene.Scene
import androidx.navigationevent.NavigationEvent

// The push enter motion is driven by the scene transform in rememberPredictiveBackTransform, so a
// back gesture can interrupt it without breaking the predictive seek.
@Composable
internal actual fun rememberPushSpec(): AnimatedContentTransitionScope<Scene<NavKey>>.() -> ContentTransform =
    { EnterTransition.None togetherWith ExitTransition.None }

// On pop the screen we return to appears immediately; only the leaving screen slides out and fades.
@Composable
internal actual fun rememberPopSpec(): AnimatedContentTransitionScope<Scene<NavKey>>.() -> ContentTransform {
    val slideDistancePx = with(LocalDensity.current) {
        PredictiveBackAnimation.NavEnterSlideDp.dp.roundToPx()
    }
    return remember(slideDistancePx) {
        val transform: AnimatedContentTransitionScope<Scene<NavKey>>.() -> ContentTransform = {
            val exit: ExitTransition = slideOutHorizontally(
                animationSpec = tween(
                    durationMillis = PredictiveBackAnimation.NavEnterMs,
                    easing = FastOutSlowInEasing,
                ),
                targetOffsetX = { slideDistancePx },
            ) + fadeOut(
                animationSpec = tween(
                    durationMillis = PredictiveBackAnimation.NavExitFadeMs,
                    easing = FastOutLinearInEasing,
                ),
            )
            EnterTransition.None togetherWith exit
        }
        transform
    }
}

@Composable
internal actual fun rememberPredictivePopSpec(): PredictivePopSpec = remember {
    { swipeEdge ->
        val direction = if (swipeEdge == NavigationEvent.EDGE_RIGHT) -1 else 1
        // 1px shift only carries the transition duration; predictive visuals are driven by the scene transform.
        EnterTransition.None togetherWith slideOutHorizontally(
            animationSpec = tween(
                durationMillis = PredictiveBackAnimation.PredictiveSeekMs,
                easing = LinearEasing,
            ),
            targetOffsetX = { direction },
        )
    }
}

internal actual fun predictiveBackCommitDelayMillis(progress: Float): Int =
    appNavPredictiveCommitDurationMs(progress = progress)
