package epicarchitect.breakbadhabits.infrastructure

import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Clock
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

val Ticks: State<Instant> by lazy {
    val state = mutableStateOf(Clock.System.now())
    CoroutineScope(Dispatchers.Default).launch {
        while (true) {
            state.value = Clock.System.now()
            delay(1.seconds)
        }
    }
    state
}
