package epicarchitect.breakbadhabits.review

import androidx.activity.ComponentActivity
import ru.rustore.sdk.core.util.toSuspendResult
import ru.rustore.sdk.review.RuStoreReviewManagerFactory

class RuStoreReviewPrompt : AndroidReviewPromptBase() {
    override suspend fun launchReview(host: ComponentActivity) {
        val manager = RuStoreReviewManagerFactory.create(host)
        val reviewInfo = manager.requestReviewFlow().toSuspendResult().getOrThrow()
        manager.launchReviewFlow(reviewInfo).toSuspendResult().getOrThrow()
    }
}
