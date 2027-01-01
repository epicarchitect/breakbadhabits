package epicarchitect.breakbadhabits.uikit

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.NavigationEventTransitionState
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

private val BottomSheetPredictiveBackShift = 24.dp

@Stable
@OptIn(ExperimentalMaterial3Api::class)
internal class AppModalBottomSheetState internal constructor(
    internal val sheetState: SheetState,
    private val scope: CoroutineScope,
) {
    fun dismiss() {
        scope.launch { sheetState.hide() }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun rememberAppModalBottomSheetState(): AppModalBottomSheetState {
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    )
    val scope = rememberCoroutineScope()
    return remember(sheetState, scope) {
        AppModalBottomSheetState(sheetState = sheetState, scope = scope)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AppModalBottomSheet(
    state: AppModalBottomSheetState,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val predictiveBackShift = remember { Animatable(0f) }
    val shiftPx = with(LocalDensity.current) { BottomSheetPredictiveBackShift.toPx() }
    val currentOnDismissRequest by rememberUpdatedState(onDismissRequest)

    LaunchedEffect(state) {
        var shown = false
        snapshotFlow {
            val sheet = state.sheetState
            Triple(
                first = sheet.targetValue,
                second = sheet.currentValue,
                third = sheet.isAnimationRunning,
            )
        }.collect { (target, current, running) ->
            if (target == SheetValue.Expanded) shown = true
            if (running || !shown || target != SheetValue.Hidden) return@collect
            if (current == SheetValue.Hidden) currentOnDismissRequest()
        }
    }

    ModalBottomSheet(
        onDismissRequest = {},
        sheetState = state.sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        dragHandle = null,
        properties = ModalBottomSheetProperties(shouldDismissOnBackPress = false),
        modifier = modifier.graphicsLayer {
            translationY = predictiveBackShift.value * shiftPx
        },
    ) {
        BottomSheetPredictiveBackEffect(
            shift = predictiveBackShift,
            onDismiss = state::dismiss,
        )
        content()
    }
}

@Composable
private fun BottomSheetPredictiveBackEffect(
    shift: Animatable<Float, AnimationVector1D>,
    onDismiss: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val backState = rememberNavigationEventState(currentInfo = NavigationEventInfo.None)
    NavigationBackHandler(
        state = backState,
        isBackEnabled = true,
        onBackCancelled = {
            scope.launch {
                shift.animateTo(targetValue = 0f)
            }
        },
        onBackCompleted = onDismiss,
    )
    LaunchedEffect(backState) {
        snapshotFlow { backState.transitionState }.collect { transitionState ->
            if (transitionState is NavigationEventTransitionState.InProgress) {
                shift.snapTo(transitionState.latestEvent.progress)
            }
        }
    }
}
