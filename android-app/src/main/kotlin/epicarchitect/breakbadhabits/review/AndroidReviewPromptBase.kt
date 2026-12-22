package epicarchitect.breakbadhabits.review

import androidx.activity.ComponentActivity
import androidx.lifecycle.Lifecycle
import epicarchitect.breakbadhabits.infrastructure.AnalyticsOperator
import kotlin.coroutines.cancellation.CancellationException

abstract class AndroidReviewPromptBase : AndroidReviewPrompt {
    private var activity: ComponentActivity? = null

    override fun attach(activity: ComponentActivity) {
        this.activity = activity
    }

    override fun detach() {
        activity = null
    }

    override suspend fun requestReview() {
        val host = activity ?: return
        try {
            if (!host.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED) ||
                !ReviewPromptState.canRequest()
            ) {
                return
            }
            launchReview(host)
            ReviewPromptState.markRequested()
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (exception: Exception) {
            AnalyticsOperator.logError(exception)
        }
    }

    protected abstract suspend fun launchReview(host: ComponentActivity)
}
