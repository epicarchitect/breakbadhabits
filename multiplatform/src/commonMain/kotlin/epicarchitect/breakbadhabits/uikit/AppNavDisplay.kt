package epicarchitect.breakbadhabits.uikit

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavEntryDecorator
import androidx.navigation3.runtime.rememberDecoratedNavEntries
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.scene.SceneInfo
import androidx.navigation3.scene.SceneStrategy
import androidx.navigation3.scene.SinglePaneSceneStrategy
import androidx.navigation3.scene.rememberSceneState
import androidx.navigation3.ui.NavDisplay
import androidx.navigationevent.NavigationEvent
import androidx.navigationevent.NavigationEventTransitionState
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.launch

internal enum class AppNavGestureResult { Committed, Cancelled }

internal class AppNavGestures {
    var active by mutableStateOf(false)
    var progress by mutableFloatStateOf(0f)
    var direction by mutableIntStateOf(1)
    var departingContentKey: Any? = null

    val results = MutableSharedFlow<AppNavGestureResult>(
        extraBufferCapacity = 1,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )
}

private val AppNavFadeHoldEasing = Easing { fraction ->
    val fadeProgress = fraction - PredictiveBackAnimation.FadeHoldFraction
    (fadeProgress / (1f - PredictiveBackAnimation.FadeHoldFraction))
        .coerceIn(minimumValue = 0f, maximumValue = 1f)
}

@Composable
internal fun <T : Any> AppNavDisplay(
    backStack: List<T>,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    entryProvider: (T) -> NavEntry<T>,
) {
    val focusManager = LocalFocusManager.current
    val coroutineScope = rememberCoroutineScope()
    val gestures = remember { AppNavGestures() }
    val entries = rememberDecoratedNavEntries(
        backStack = backStack,
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberRetainedValuesNavEntryDecorator(),
            rememberAppNavSceneDecorator(gestures = gestures),
        ),
        entryProvider = entryProvider,
    )
    val sceneStrategies = remember { listOf<SceneStrategy<T>>(SinglePaneSceneStrategy()) }
    val sceneState = rememberSceneState(
        entries = entries,
        sceneStrategies = sceneStrategies,
        onBack = onBack,
    )
    val gestureState = rememberNavigationEventState(
        currentInfo = SceneInfo(sceneState.currentScene),
        backInfo = sceneState.previousScenes.map { SceneInfo(it) },
    )
    val previousEntriesSize = sceneState.currentScene.previousEntries.size
    NavigationBackHandler(
        state = gestureState,
        isBackEnabled = previousEntriesSize > 0,
        onBackCancelled = {
            gestures.results.tryEmit(AppNavGestureResult.Cancelled)
        },
        onBackCompleted = {
            focusManager.clearFocus()
            val popCount = entries.size - previousEntriesSize
            val commitDurationMillis = appNavPredictiveCommitDurationMs(progress = gestures.progress)
            gestures.results.tryEmit(AppNavGestureResult.Committed)
            coroutineScope.launch {
                delay(commitDurationMillis.toLong())
                repeat(popCount) { onBack() }
            }
        },
    )
    LaunchedEffect(gestureState) {
        snapshotFlow { gestureState.transitionState }.collect { transitionState ->
            when (transitionState) {
                is NavigationEventTransitionState.Idle -> gestures.active = false

                is NavigationEventTransitionState.InProgress -> {
                    val event = transitionState.latestEvent
                    gestures.direction = if (event.swipeEdge == NavigationEvent.EDGE_RIGHT) -1 else 1
                    gestures.progress = event.progress
                    gestures.active = true
                }
            }
        }
    }
    gestures.departingContentKey = entries.lastOrNull()?.contentKey
    NavDisplay(
        sceneState = sceneState,
        navigationEventState = gestureState,
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        transitionSpec = rememberPushSpec<T>(),
        popTransitionSpec = rememberPopSpec<T>(),
        predictivePopTransitionSpec = { swipeEdge ->
            appNavPredictivePopTransition(swipeEdge = swipeEdge)
        },
    )
}

@Composable
private fun <T : Any> rememberAppNavSceneDecorator(gestures: AppNavGestures): NavEntryDecorator<T> =
    remember(gestures) {
        NavEntryDecorator { entry ->
            AppNavScene(
                gestures = gestures,
                entryKey = entry.contentKey,
            ) {
                entry.Content()
            }
        }
    }

@Composable
private fun AppNavScene(
    gestures: AppNavGestures,
    entryKey: Any,
    content: @Composable () -> Unit,
) {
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
            if (result == AppNavGestureResult.Cancelled && transformed) {
                transformed = false
                coroutineScope {
                    launch {
                        entryScale.animateTo(
                            targetValue = 1f,
                            animationSpec = PredictiveBackAnimation.cancelScaleSpring,
                        )
                    }
                    launch {
                        entryTranslation.animateTo(
                            targetValue = 0f,
                            animationSpec = PredictiveBackAnimation.cancelTranslationSpring,
                        )
                    }
                }
            } else if (result == AppNavGestureResult.Committed && transformed) {
                transformed = false
                val commitDurationMillis = appNavPredictiveCommitDurationMs(progress = gestures.progress)
                val exitTranslationPx = currentWidthPx *
                    PredictiveBackAnimation.ExitSlideFraction *
                    gestures.direction
                coroutineScope {
                    launch {
                        entryTranslation.animateTo(
                            targetValue = exitTranslationPx,
                            animationSpec = tween(durationMillis = commitDurationMillis),
                        )
                    }
                    launch {
                        entryAlpha.animateTo(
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
    val cornerRadius = displayCornerRadius()
    val clipShape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                alpha = entryAlpha.value
                scaleX = entryScale.value
                scaleY = entryScale.value
                translationX = entryTranslation.value
            }
            .clip(clipShape),
    ) {
        content()
    }
}
