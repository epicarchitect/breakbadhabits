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
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.NavigationEventTransitionState
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import kotlinx.coroutines.launch

private val BottomSheetPredictiveBackShift = 24.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AppModalBottomSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    )
    val predictiveBackShift = remember { Animatable(0f) }
    val shiftPx = with(LocalDensity.current) { BottomSheetPredictiveBackShift.toPx() }

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        dragHandle = null,
        properties = ModalBottomSheetProperties(shouldDismissOnBackPress = false),
        modifier = modifier.graphicsLayer {
            translationY = predictiveBackShift.value * shiftPx
        },
    ) {
        BottomSheetPredictiveBackEffect(
            sheetState = sheetState,
            shift = predictiveBackShift,
            onDismiss = onDismissRequest,
        )
        content()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BottomSheetPredictiveBackEffect(
    sheetState: SheetState,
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
        onBackCompleted = {
            scope
                .launch { sheetState.hide() }
                .invokeOnCompletion {
                    if (!sheetState.isVisible) {
                        onDismiss()
                    }
                }
        },
    )
    LaunchedEffect(backState) {
        snapshotFlow { backState.transitionState }.collect { transitionState ->
            if (transitionState is NavigationEventTransitionState.InProgress) {
                shift.snapTo(transitionState.latestEvent.progress)
            }
        }
    }
}
