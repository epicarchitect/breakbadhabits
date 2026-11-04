package epicarchitect.breakbadhabits.premium

sealed interface PremiumState {
    data object Loading : PremiumState
    data object NotActive : PremiumState
    data object Active : PremiumState
}
