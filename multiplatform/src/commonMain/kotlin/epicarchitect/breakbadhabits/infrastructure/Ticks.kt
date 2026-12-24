package epicarchitect.breakbadhabits.infrastructure

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Clock
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

private val tickerTime = mutableStateOf(Clock.System.now())
private var tickerSubscribers = 0
private var tickerJob: Job? = null

@Composable
fun rememberTicks(): () -> Instant {
    DisposableEffect(Unit) {
        tickerSubscribers++
        if (tickerSubscribers == 1) {
            tickerJob = CoroutineScope(Dispatchers.Default).launch {
                while (true) {
                    tickerTime.value = Clock.System.now()
                    delay(1.seconds)
                }
            }
        }
        onDispose {
            tickerSubscribers--
            if (tickerSubscribers == 0) {
                tickerJob?.cancel()
                tickerJob = null
            }
        }
    }
    return remember { { tickerTime.value } }
}
