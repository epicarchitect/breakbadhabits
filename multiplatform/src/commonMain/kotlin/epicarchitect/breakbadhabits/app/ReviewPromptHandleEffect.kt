package epicarchitect.breakbadhabits.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.navigation3.runtime.NavKey
import epicarchitect.breakbadhabits.infrastructure.ReviewPrompter
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds

@Composable
internal fun ReviewPromptHandleEffect() {
    val navBackStack = LocalNavBackStack.current
    LaunchedEffect(Unit) {
        var previousRoute: NavKey? = null
        snapshotFlow { navBackStack.lastOrNull() }.collect { route ->
            if (previousRoute is AppRoute.HabitDetails && route is AppRoute.Home) {
                delay(200.milliseconds)
                if (navBackStack.lastOrNull() is AppRoute.Home) {
                    ReviewPrompter.requestReview()
                }
            }
            previousRoute = route
        }
    }
}
