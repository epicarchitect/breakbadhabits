package epicarchitect.breakbadhabits.review

import androidx.activity.ComponentActivity
import androidx.lifecycle.Lifecycle
import ru.rustore.sdk.core.util.toSuspendResult
import ru.rustore.sdk.review.RuStoreReviewManagerFactory
import kotlin.coroutines.cancellation.CancellationException

class RuStoreReviewPrompt : AndroidReviewPrompt {
    private var activity: ComponentActivity? = null

    override fun attach(activity: ComponentActivity) {
        this.activity = activity
    }

    override fun detach() {
        activity = null
    }

    override suspend fun requestReview() {
        val host = activity
        try {
            if (host != null &&
                host.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED) &&
                ReviewPromptState.canRequest()
            ) {
                ReviewPromptState.markRequested()

                val manager = RuStoreReviewManagerFactory.create(host)
                val reviewInfo = manager.requestReviewFlow().toSuspendResult().getOrThrow()
                manager.launchReviewFlow(reviewInfo).toSuspendResult().getOrThrow()
            }
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (_: Exception) {
        }
    }
}
