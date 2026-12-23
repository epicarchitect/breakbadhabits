package epicarchitect.breakbadhabits.infrastructure

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.produceState
import kotlinx.coroutines.delay
import kotlin.time.Clock
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

@Composable
fun rememberTicks(): State<Instant> = produceState(
    initialValue = Clock.System.now(),
) {
    while (true) {
        delay(1.seconds)
        value = Clock.System.now()
    }
}
