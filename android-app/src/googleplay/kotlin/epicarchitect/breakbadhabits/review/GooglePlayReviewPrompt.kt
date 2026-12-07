package epicarchitect.breakbadhabits.review

import androidx.activity.ComponentActivity
import androidx.lifecycle.Lifecycle
import com.google.android.play.core.ktx.launchReview
import com.google.android.play.core.ktx.requestReview
import com.google.android.play.core.review.ReviewManagerFactory
import kotlin.coroutines.cancellation.CancellationException

class GooglePlayReviewPrompt : AndroidReviewPrompt {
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

                val manager = ReviewManagerFactory.create(host)
                val reviewInfo = manager.requestReview()
                manager.launchReview(activity = host, reviewInfo = reviewInfo)
            }
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (_: Exception) {
        }
    }
}
