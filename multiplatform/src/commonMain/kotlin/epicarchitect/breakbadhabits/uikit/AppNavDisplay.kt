package epicarchitect.breakbadhabits.uikit

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavEntryDecorator
import androidx.navigation3.runtime.NavKey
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
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.launch

internal enum class AppNavGestureResult { Committed, Cancelled }

internal class AppNavGestures {
    var active by mutableStateOf(false)
    var progress by mutableFloatStateOf(0f)
    var direction by mutableIntStateOf(1)
    var departingContentKey by mutableStateOf<Any?>(null)

    var handledTopKey: Any? = null
    var previousStackSize = 0
    var hasNavigated = false
    var pendingEnter = false

    val results = MutableSharedFlow<AppNavGestureResult>(
        extraBufferCapacity = 1,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )
}

@Composable
internal fun AppNavDisplay(
    backStack: NavBackStack<NavKey>,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    entryProvider: (NavKey) -> NavEntry<NavKey>,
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
    val sceneStrategies = remember { listOf<SceneStrategy<NavKey>>(SinglePaneSceneStrategy()) }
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
            commitPredictiveBack(
                gestures = gestures,
                backStack = backStack,
                departingRoute = backStack.lastOrNull(),
                popCount = entries.size - previousEntriesSize,
                onBack = onBack,
                scope = coroutineScope,
            )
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
    val departingContentKey = entries.lastOrNull()?.contentKey
    if (departingContentKey != gestures.handledTopKey) {
        gestures.handledTopKey = departingContentKey
        gestures.pendingEnter = gestures.hasNavigated && backStack.size > gestures.previousStackSize
        gestures.previousStackSize = backStack.size
        gestures.hasNavigated = true
    }
    SideEffect { gestures.departingContentKey = departingContentKey }
    NavDisplay(
        sceneState = sceneState,
        navigationEventState = gestureState,
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        transitionSpec = rememberPushSpec(),
        popTransitionSpec = rememberPopSpec(),
        predictivePopTransitionSpec = rememberPredictivePopSpec(),
    )
}

private fun commitPredictiveBack(
    gestures: AppNavGestures,
    backStack: NavBackStack<NavKey>,
    departingRoute: NavKey?,
    popCount: Int,
    onBack: () -> Unit,
    scope: CoroutineScope,
) {
    val commitDelayMillis = predictiveBackCommitDelayMillis(progress = gestures.progress)
    gestures.active = false
    gestures.results.tryEmit(AppNavGestureResult.Committed)
    val pop = {
        if (popCount == 1) {
            departingRoute?.let { route -> backStack.removeAll { it == route } }
        } else {
            repeat(popCount) { onBack() }
        }
    }
    if (commitDelayMillis <= 0) {
        pop()
    } else {
        scope.launch {
            delay(commitDelayMillis.toLong())
            pop()
        }
    }
}

@Composable
private fun rememberAppNavSceneDecorator(gestures: AppNavGestures): NavEntryDecorator<NavKey> = remember(gestures) {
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
    val transform = rememberPredictiveBackTransform(gestures = gestures, entryKey = entryKey)
    Box(modifier = Modifier.fillMaxSize().then(transform)) {
        content()
    }
}
