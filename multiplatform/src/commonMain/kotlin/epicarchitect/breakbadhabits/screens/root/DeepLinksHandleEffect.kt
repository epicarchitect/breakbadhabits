package epicarchitect.breakbadhabits.screens.root

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import epicarchitect.breakbadhabits.infrastructure.AppDatabase
import epicarchitect.breakbadhabits.infrastructure.DeepLinkChannel
import kotlinx.coroutines.flow.first

@Composable
internal fun DeepLinksHandleEffect() {
    val navBackStack = LocalNavBackStack.current
    LaunchedEffect(Unit) {
        for (deepLink in DeepLinkChannel) {
            if (deepLink is RootRoute.HabitDetails &&
                AppDatabase.habitsDao.habitById(deepLink.habitId).first() == null
            ) {
                // A link to a missing habit is ignored so it never closes the current screen or draft.
                continue
            }
            navBackStack.push(deepLink)
        }
    }
}
