package epicarchitect.breakbadhabits.uikit

import android.view.RoundedCorner
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

private val AppNavFadeHoldEasing = Easing { fraction ->
    val fadeProgress = fraction - PredictiveBackAnimation.FadeHoldFraction
    (fadeProgress / (1f - PredictiveBackAnimation.FadeHoldFraction))
        .coerceIn(minimumValue = 0f, maximumValue = 1f)
}

@Composable
internal actual fun rememberPredictiveBackTransform(
    gestures: AppNavGestures,
    entryKey: Any,
): Modifier {
    val density = LocalDensity.current
    val currentEdgeGapPx by rememberUpdatedState(
        with(density) { PredictiveBackAnimation.EdgeGapDp.dp.toPx() },
    )
    val currentWidthPx by rememberUpdatedState(
        LocalWindowInfo.current.containerSize.width.toFloat(),
    )
    val entryScale = remember { Animatable(1f) }
    val entryTranslation = remember { Animatable(0f) }
    val entryAlpha = remember { Animatable(1f) }
    var transformed by remember { mutableStateOf(false) }

    LaunchedEffect(gestures, entryKey) {
        snapshotFlow { gestures.active to gestures.progress }.collect { _ ->
            if (gestures.active && entryKey == gestures.departingContentKey) {
                transformed = true
                entryScale.snapTo(appNavPredictiveScale(progress = gestures.progress))
                entryTranslation.snapTo(
                    appNavPredictiveFollowPx(
                        progress = gestures.progress,
                        widthPx = currentWidthPx,
                        edgeGapPx = currentEdgeGapPx,
                    ) * gestures.direction,
                )
                entryAlpha.snapTo(1f)
            }
        }
    }
    LaunchedEffect(gestures, entryKey) {
        gestures.results.collect { result ->
            if (transformed) {
                transformed = false
                animatePredictiveBackResult(
                    result = result,
                    gestures = gestures,
                    scale = entryScale,
                    translation = entryTranslation,
                    alpha = entryAlpha,
                    widthPx = currentWidthPx,
                )
            }
        }
    }
    val cornerRadius = displayCornerRadius()
    val clipShape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }
    return Modifier
        .graphicsLayer {
            alpha = entryAlpha.value
            scaleX = entryScale.value
            scaleY = entryScale.value
            translationX = entryTranslation.value
        }
        .clip(clipShape)
}

private suspend fun animatePredictiveBackResult(
    result: AppNavGestureResult,
    gestures: AppNavGestures,
    scale: Animatable<Float, AnimationVector1D>,
    translation: Animatable<Float, AnimationVector1D>,
    alpha: Animatable<Float, AnimationVector1D>,
    widthPx: Float,
) {
    when (result) {
        AppNavGestureResult.Cancelled -> coroutineScope {
            launch {
                scale.animateTo(
                    targetValue = 1f,
                    animationSpec = PredictiveBackAnimation.cancelScaleSpring,
                )
            }
            launch {
                translation.animateTo(
                    targetValue = 0f,
                    animationSpec = PredictiveBackAnimation.cancelTranslationSpring,
                )
            }
        }

        AppNavGestureResult.Committed -> {
            val commitDurationMillis = appNavPredictiveCommitDurationMs(progress = gestures.progress)
            val exitTranslationPx = widthPx *
                PredictiveBackAnimation.ExitSlideFraction *
                gestures.direction
            coroutineScope {
                launch {
                    translation.animateTo(
                        targetValue = exitTranslationPx,
                        animationSpec = tween(durationMillis = commitDurationMillis),
                    )
                }
                launch {
                    alpha.animateTo(
                        targetValue = 0f,
                        animationSpec = tween(
                            durationMillis = commitDurationMillis,
                            easing = AppNavFadeHoldEasing,
                        ),
                    )
                }
            }
        }
    }
}

@Composable
private fun displayCornerRadius(): Dp {
    val view = LocalView.current
    val density = LocalDensity.current
    val display = view.display ?: return 0.dp
    val radiusPx = listOf(
        RoundedCorner.POSITION_TOP_LEFT,
        RoundedCorner.POSITION_TOP_RIGHT,
        RoundedCorner.POSITION_BOTTOM_LEFT,
        RoundedCorner.POSITION_BOTTOM_RIGHT,
    ).maxOf { display.getRoundedCorner(it)?.radius ?: 0 }
    return with(density) { radiusPx.toDp() }
}
