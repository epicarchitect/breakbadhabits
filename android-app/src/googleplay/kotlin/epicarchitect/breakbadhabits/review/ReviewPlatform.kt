package epicarchitect.breakbadhabits.review

import androidx.activity.ComponentActivity

object ReviewPlatform {
    fun create(activity: ComponentActivity): ReviewPrompt = GooglePlayReviewPrompt(activity)
}
