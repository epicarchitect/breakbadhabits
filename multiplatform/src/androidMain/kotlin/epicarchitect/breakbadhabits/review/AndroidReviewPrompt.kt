package epicarchitect.breakbadhabits.review

import androidx.activity.ComponentActivity

interface AndroidReviewPrompt : ReviewPrompt {
    fun attach(activity: ComponentActivity)
    fun detach()
}
