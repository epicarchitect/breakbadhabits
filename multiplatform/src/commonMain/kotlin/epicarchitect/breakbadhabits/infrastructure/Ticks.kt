package epicarchitect.breakbadhabits.infrastructure

import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import kotlinx.coroutines.delay
import kotlin.time.Clock
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

@Composable
fun rememberTicks(): () -> Instant {
    val currentTime = produceState(Clock.System.now()) {
        while (true) {
            value = Clock.System.now()
            delay(1.seconds)
        }
    }
    return remember { { currentTime.value } }
}
