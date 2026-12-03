package epicarchitect.breakbadhabits.review

object UnavailableReviewPrompt : ReviewPrompt {
    override suspend fun requestReview() = Unit
}
