package epicarchitect.breakbadhabits.app

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable
import kotlin.uuid.Uuid

@Serializable
sealed interface AppRoute : NavKey {

    @Serializable
    data object Home : AppRoute

    @Serializable
    data object Paywall : AppRoute

    @Serializable
    data object Settings : AppRoute

    @Serializable
    data object HabitsWidgetPin : AppRoute

    @Serializable
    data object HabitsWidgetPremium : AppRoute

    @Serializable
    data class HabitDetails(val habitId: Uuid) : AppRoute

    @Serializable
    data class HabitEditing(val habitId: Uuid?) : AppRoute

    @Serializable
    data class HabitEventRecordsDetails(val habitId: Uuid) : AppRoute
}
