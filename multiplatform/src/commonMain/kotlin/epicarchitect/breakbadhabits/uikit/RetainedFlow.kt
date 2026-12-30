package epicarchitect.breakbadhabits.uikit

import androidx.compose.runtime.Composable
import androidx.compose.runtime.retain.RetainObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import androidx.compose.runtime.retain.retain as retainValue

@Composable
fun <T> retain(
    vararg keys: Any?,
    initial: T,
    flow: () -> Flow<T>,
): T {
    val holder = retainValue(*keys) {
        RetainedFlowState(flow = flow(), initial = initial)
    }
    return holder.stateFlow.collectAsStateWithLifecycle().value
}

@Composable
fun <T : Any> retain(
    vararg keys: Any?,
    flow: () -> Flow<T?>,
): T? = retain(
    keys = keys,
    initial = null,
    flow = flow,
)

private class RetainedFlowState<T>(
    flow: Flow<T>,
    initial: T,
) : RetainObserver {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    val stateFlow: StateFlow<T> = flow.stateIn(
        scope = scope,
        started = SharingStarted.WhileSubscribed(stopTimeoutMillis = 5_000L),
        initialValue = initial,
    )

    override fun onRetained() = Unit

    override fun onEnteredComposition() = Unit

    override fun onExitedComposition() = Unit

    override fun onRetired() {
        scope.cancel()
    }

    override fun onUnused() {
        scope.cancel()
    }
}
