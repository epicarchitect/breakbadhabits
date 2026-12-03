package epicarchitect.breakbadhabits.review

import androidx.activity.ComponentActivity
import androidx.lifecycle.Lifecycle
import com.google.android.play.core.ktx.launchReview
import com.google.android.play.core.ktx.requestReview
import com.google.android.play.core.review.ReviewManagerFactory
import kotlin.coroutines.cancellation.CancellationException

class GooglePlayReviewPrompt(
    private val activity: ComponentActivity
) : ReviewPrompt {
    private val state = ReviewPromptState(activity)

    override suspend fun requestReview() {
        try {
            if (!activity.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) return
            if (!state.canRequest()) return

            state.markRequested()

            val manager = ReviewManagerFactory.create(activity)
            val reviewInfo = manager.requestReview()
            manager.launchReview(activity, reviewInfo)
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (_: Exception) {
        }
    }
}
