package epicarchitect.breakbadhabits.remoteconfig

import epicarchitect.breakbadhabits.infrastructure.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

private const val REMOTE_CONFIG_URL = "https://epicarchitect.github.io/break-bad-habits/config.json"

object RemoteConfigStore {
    val state: StateFlow<RemoteConfig?>
        field = MutableStateFlow(null)

    @Suppress("TooGenericExceptionCaught")
    suspend fun refresh() {
        try {
            state.value = HttpClient.get(REMOTE_CONFIG_URL).body()
        } catch (throwable: Exception) {
            if (throwable is CancellationException) throw throwable
        }
    }
}
