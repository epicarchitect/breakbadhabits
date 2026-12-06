package epicarchitect.breakbadhabits.review

object ReviewPlatform {
    fun create(): ReviewPrompt = GooglePlayReviewPrompt()
}
