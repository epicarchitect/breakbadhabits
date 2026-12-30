package epicarchitect.breakbadhabits.uikit

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith

private const val AppNavTransitionDelayMillis = 300
private const val AppNavEnterDurationMillis = 200
private const val AppNavExitDurationMillis = 160

fun appNavTransition() = fadeIn(
    animationSpec = tween(
        durationMillis = AppNavEnterDurationMillis,
        delayMillis = AppNavTransitionDelayMillis,
        easing = FastOutSlowInEasing,
    ),
) togetherWith fadeOut(
    animationSpec = tween(
        durationMillis = AppNavExitDurationMillis,
        delayMillis = AppNavTransitionDelayMillis,
    ),
)

fun appNavPopTransition() = fadeIn(tween(160)) togetherWith fadeOut(tween(120))
