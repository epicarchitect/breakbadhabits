package epicarchitect.breakbadhabits.review

import androidx.activity.ComponentActivity
import com.google.android.play.core.ktx.launchReview
import com.google.android.play.core.ktx.requestReview
import com.google.android.play.core.review.ReviewManagerFactory

class GooglePlayReviewPrompt : AndroidReviewPromptBase() {
    override suspend fun launchReview(host: ComponentActivity) {
        val manager = ReviewManagerFactory.create(host)
        val reviewInfo = manager.requestReview()
        manager.launchReview(activity = host, reviewInfo = reviewInfo)
    }
}
