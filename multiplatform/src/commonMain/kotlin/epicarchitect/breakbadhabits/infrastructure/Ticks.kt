package epicarchitect.breakbadhabits.infrastructure

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.produceState
import kotlinx.coroutines.delay
import kotlin.time.Clock
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

@Composable
fun rememberTicksState(): State<Instant> = produceState(
    initialValue = Instant.fromEpochSeconds(Clock.System.now().epochSeconds),
) {
    while (true) {
        value = Instant.fromEpochSeconds(Clock.System.now().epochSeconds)
        delay(1.seconds)
    }
}
