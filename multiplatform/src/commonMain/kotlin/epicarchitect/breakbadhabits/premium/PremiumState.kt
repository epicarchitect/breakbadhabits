package epicarchitect.breakbadhabits.premium

import epicarchitect.breakbadhabits.database.PremiumStatus

sealed interface PremiumState {
    data object Loading : PremiumState
    data object NotActive : PremiumState
    data class Active(val status: PremiumStatus) : PremiumState
}
