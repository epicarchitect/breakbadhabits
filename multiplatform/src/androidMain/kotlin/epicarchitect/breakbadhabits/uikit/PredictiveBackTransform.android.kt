package epicarchitect.breakbadhabits.uikit

import android.view.RoundedCorner
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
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
    val enterSlidePx = with(density) { PredictiveBackAnimation.NavEnterSlideDp.dp.toPx() }
    val entering = remember { entryKey == gestures.handledTopKey && gestures.pendingEnter }
    val entryScale = remember { Animatable(1f) }
    val entryTranslation = remember { Animatable(if (entering) enterSlidePx else 0f) }
    val entryDownShift = remember { Animatable(0f) }
    val entryAlpha = remember { Animatable(if (entering) 0f else 1f) }
    val scrimAlpha = remember { Animatable(0f) }

    LaunchedEffect(entering) {
        if (entering) {
            enterScene(
                gestures = gestures,
                scale = entryScale,
                translation = entryTranslation,
                downShift = entryDownShift,
                alpha = entryAlpha,
                enterSlidePx = enterSlidePx,
            )
        }
    }
    NavGestureEffect(
        gestures = gestures,
        entryKey = entryKey,
        scale = entryScale,
        translation = entryTranslation,
        downShift = entryDownShift,
        alpha = entryAlpha,
    )
    NavArrivalEffect(
        gestures = gestures,
        entryKey = entryKey,
        scale = entryScale,
        translation = entryTranslation,
        downShift = entryDownShift,
        alpha = entryAlpha,
    )
    PredictiveBackScrimEffect(
        gestures = gestures,
        entryKey = entryKey,
        scrimAlpha = scrimAlpha,
    )
    val cornerRadius = maxOf(displayCornerRadius(), PredictiveBackAnimation.CardCornerRadiusDp.dp)
    val clipShape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }
    val cornerRadiusPx = with(density) { cornerRadius.toPx() }
    return predictiveBackSceneModifier(
        scale = entryScale,
        translation = entryTranslation,
        downShift = entryDownShift,
        alpha = entryAlpha,
        scrimAlpha = scrimAlpha,
        clipShape = clipShape,
        cornerRadiusPx = cornerRadiusPx,
    )
}

@Composable
private fun NavGestureEffect(
    gestures: AppNavGestures,
    entryKey: Any,
    scale: Animatable<Float, AnimationVector1D>,
    translation: Animatable<Float, AnimationVector1D>,
    downShift: Animatable<Float, AnimationVector1D>,
    alpha: Animatable<Float, AnimationVector1D>,
) {
    val currentWidthPx by rememberUpdatedState(
        LocalWindowInfo.current.containerSize.width.toFloat(),
    )
    val currentDownShiftPx by rememberUpdatedState(
        with(LocalDensity.current) { PredictiveBackAnimation.DownShiftDp.dp.toPx() },
    )
    var transformed by remember { mutableStateOf(false) }
    var gestureBaseTranslation by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(gestures, entryKey) {
        snapshotFlow { gestures.active to gestures.progress }.collect { _ ->
            if (gestures.active && entryKey == gestures.departingContentKey) {
                if (!transformed) {
                    gestureBaseTranslation = translation.value
                }
                transformed = true
                scale.snapTo(appNavPredictiveScale(progress = gestures.progress))
                translation.snapTo(
                    gestureBaseTranslation +
                        appNavPredictiveFollowPx(
                            progress = gestures.progress,
                            widthPx = currentWidthPx,
                        ) * gestures.direction,
                )
                downShift.snapTo(
                    gestures.progress.coerceIn(minimumValue = 0f, maximumValue = 1f) *
                        currentDownShiftPx,
                )
            }
        }
    }
    LaunchedEffect(gestures, entryKey) {
        gestures.results.collect { result ->
            if (transformed) {
                transformed = false
                handleNavResult(
                    result = result,
                    gestures = gestures,
                    entryKey = entryKey,
                    scale = scale,
                    translation = translation,
                    downShift = downShift,
                    alpha = alpha,
                    widthPx = currentWidthPx,
                )
            }
        }
    }
}

@Composable
private fun NavArrivalEffect(
    gestures: AppNavGestures,
    entryKey: Any,
    scale: Animatable<Float, AnimationVector1D>,
    translation: Animatable<Float, AnimationVector1D>,
    downShift: Animatable<Float, AnimationVector1D>,
    alpha: Animatable<Float, AnimationVector1D>,
) {
    val currentEnterSlidePx by rememberUpdatedState(
        with(LocalDensity.current) { PredictiveBackAnimation.NavEnterSlideDp.dp.toPx() },
    )
    val initiallyTop = remember { entryKey == gestures.handledTopKey }
    LaunchedEffect(gestures, entryKey) {
        var wasTop = initiallyTop
        snapshotFlow { entryKey == gestures.departingContentKey }.collect { isTop ->
            val arrivedToTop = isTop && !wasTop
            wasTop = isTop
            if (!arrivedToTop || gestures.active) return@collect
            val resetNeeded = alpha.value < 1f ||
                scale.value != 1f ||
                downShift.value != 0f
            if (!resetNeeded) return@collect
            launch {
                enterScene(
                    gestures = gestures,
                    scale = scale,
                    translation = translation,
                    downShift = downShift,
                    alpha = alpha,
                    enterSlidePx = currentEnterSlidePx,
                )
            }
        }
    }
}

private suspend fun enterScene(
    gestures: AppNavGestures,
    scale: Animatable<Float, AnimationVector1D>,
    translation: Animatable<Float, AnimationVector1D>,
    downShift: Animatable<Float, AnimationVector1D>,
    alpha: Animatable<Float, AnimationVector1D>,
    enterSlidePx: Float,
) {
    scale.snapTo(1f)
    downShift.snapTo(0f)
    if (!gestures.pendingEnter) {
        translation.snapTo(0f)
        alpha.snapTo(1f)
        return
    }
    alpha.snapTo(0f)
    translation.snapTo(enterSlidePx)
    coroutineScope {
        launch {
            translation.animateTo(
                targetValue = 0f,
                animationSpec = tween(
                    durationMillis = PredictiveBackAnimation.NavEnterMs,
                    easing = FastOutSlowInEasing,
                ),
            )
        }
        launch {
            alpha.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = PredictiveBackAnimation.NavEnterMs,
                    easing = FastOutSlowInEasing,
                ),
            )
        }
    }
}

@Composable
private fun PredictiveBackScrimEffect(
    gestures: AppNavGestures,
    entryKey: Any,
    scrimAlpha: Animatable<Float, AnimationVector1D>,
) {
    LaunchedEffect(gestures, entryKey) {
        snapshotFlow {
            gestures.active to (entryKey == gestures.departingContentKey)
        }.collect { (active, isDeparting) ->
            if (active && !isDeparting) {
                scrimAlpha.snapTo(PredictiveBackAnimation.ScrimAlpha)
            } else if (!active && scrimAlpha.value > 0f) {
                scrimAlpha.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = PredictiveBackAnimation.BaseMs),
                )
            }
        }
    }
}

private fun predictiveBackSceneModifier(
    scale: Animatable<Float, AnimationVector1D>,
    translation: Animatable<Float, AnimationVector1D>,
    downShift: Animatable<Float, AnimationVector1D>,
    alpha: Animatable<Float, AnimationVector1D>,
    scrimAlpha: Animatable<Float, AnimationVector1D>,
    clipShape: Shape,
    cornerRadiusPx: Float,
): Modifier = Modifier
    .graphicsLayer {
        this.alpha = alpha.value
        scaleX = scale.value
        scaleY = scale.value
        translationX = translation.value
        translationY = downShift.value
        shape = clipShape
        clip = true
        shadowElevation = (1f - scale.value)
            .div(PredictiveBackAnimation.ScaleReduction)
            .coerceIn(minimumValue = 0f, maximumValue = 1f) * 20.dp.toPx()
    }
    .drawWithContent {
        drawContent()
        val scrim = scrimAlpha.value
        if (scrim > 0f) {
            drawRect(color = Color.Black, alpha = scrim)
        }
        val borderProgress = (1f - scale.value)
            .div(PredictiveBackAnimation.ScaleReduction)
            .coerceIn(minimumValue = 0f, maximumValue = 1f)
        if (borderProgress > 0f) {
            drawRoundRect(
                color = Color.White.copy(alpha = 0.12f * borderProgress),
                size = size,
                cornerRadius = CornerRadius(cornerRadiusPx),
                style = Stroke(width = 1.dp.toPx()),
            )
        }
    }

private suspend fun handleNavResult(
    result: AppNavGestureResult,
    gestures: AppNavGestures,
    entryKey: Any,
    scale: Animatable<Float, AnimationVector1D>,
    translation: Animatable<Float, AnimationVector1D>,
    downShift: Animatable<Float, AnimationVector1D>,
    alpha: Animatable<Float, AnimationVector1D>,
    widthPx: Float,
) {
    animatePredictiveBackResult(
        result = result,
        gestures = gestures,
        scale = scale,
        translation = translation,
        downShift = downShift,
        alpha = alpha,
        widthPx = widthPx,
    )
    if (result != AppNavGestureResult.Committed) return
    // The entry can survive its pop if it was re-pushed in the same frame: bring it back visibly.
    repeat(2) { withFrameNanos { } }
    if (gestures.departingContentKey != entryKey) return
    scale.snapTo(1f)
    translation.snapTo(0f)
    downShift.snapTo(0f)
    alpha.snapTo(1f)
}

private suspend fun animatePredictiveBackResult(
    result: AppNavGestureResult,
    gestures: AppNavGestures,
    scale: Animatable<Float, AnimationVector1D>,
    translation: Animatable<Float, AnimationVector1D>,
    downShift: Animatable<Float, AnimationVector1D>,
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
            launch {
                downShift.animateTo(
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
