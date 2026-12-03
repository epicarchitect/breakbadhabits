package epicarchitect.breakbadhabits.review

import androidx.activity.ComponentActivity
import androidx.lifecycle.Lifecycle
import ru.rustore.sdk.core.util.toSuspendResult
import ru.rustore.sdk.review.RuStoreReviewManagerFactory
import kotlin.coroutines.cancellation.CancellationException

class RuStoreReviewPrompt(
    private val activity: ComponentActivity
) : ReviewPrompt {
    private val state = ReviewPromptState(activity)

    override suspend fun requestReview() {
        try {
            if (!activity.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) return
            if (!state.canRequest()) return
            state.markRequested()
            val manager = RuStoreReviewManagerFactory.create(activity)
            val reviewInfo = manager.requestReviewFlow().toSuspendResult().getOrThrow()
            manager.launchReviewFlow(reviewInfo).toSuspendResult().getOrThrow()
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (_: Exception) {
        }
    }
}
