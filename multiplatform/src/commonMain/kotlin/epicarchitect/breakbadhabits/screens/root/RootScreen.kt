package epicarchitect.breakbadhabits.screens.root

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import androidx.savedstate.serialization.SavedStateConfiguration
import epicarchitect.breakbadhabits.screens.dashboard.DashboardScreen
import epicarchitect.breakbadhabits.screens.habits.details.HabitDetailsScreen
import epicarchitect.breakbadhabits.screens.habits.editing.HabitEditingScreen
import epicarchitect.breakbadhabits.screens.habits.eventRecords.details.HabitEventRecordsDetailsScreen
import epicarchitect.breakbadhabits.screens.habits.widgets.creation.HabitWidgetPinScreen
import epicarchitect.breakbadhabits.screens.habits.widgets.creation.HabitWidgetPremiumScreen
import epicarchitect.breakbadhabits.screens.premium.PaywallScreen
import epicarchitect.breakbadhabits.screens.settings.SettingsScreen
import epicarchitect.breakbadhabits.uikit.AppTheme
import epicarchitect.breakbadhabits.uikit.appNavTransition
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.plus
import kotlinx.serialization.modules.polymorphic

val LocalNavBackStack = staticCompositionLocalOf<NavBackStack<NavKey>> {
    error("LocalNavBackStack not present")
}

fun NavBackStack<NavKey>.push(route: NavKey) {
    if (lastOrNull() != route) add(route)
}

@OptIn(ExperimentalSerializationApi::class)
private val rootSavedStateConfiguration = SavedStateConfiguration {
    serializersModule += SerializersModule {
        polymorphic(NavKey::class) {
            subclassesOfSealed<RootRoute>()
        }
    }
}

@Composable
fun RootScreen(modifier: Modifier = Modifier) {
    val navBackStack = rememberNavBackStack(rootSavedStateConfiguration, RootRoute.Dashboard)

    CompositionLocalProvider(LocalNavBackStack provides navBackStack) {
        DeepLinksHandleEffect()
        ReviewPromptHandleEffect()
        AppTheme {
            NavDisplay(
                modifier = modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background),
                backStack = navBackStack,
                onBack = navBackStack::removeLastOrNull,
                transitionSpec = {
                    appNavTransition()
                },
                popTransitionSpec = {
                    appNavTransition()
                },
                predictivePopTransitionSpec = {
                    appNavTransition()
                },
                entryProvider = entryProvider {
                    entry<RootRoute.Dashboard> {
                        DashboardScreen()
                    }
                    entry<RootRoute.Settings> {
                        SettingsScreen()
                    }
                    entry<RootRoute.HabitDetails> {
                        HabitDetailsScreen(it.habitId)
                    }
                    entry<RootRoute.Paywall> {
                        PaywallScreen()
                    }
                    entry<RootRoute.HabitEditing> {
                        HabitEditingScreen(it.habitId)
                    }
                    entry<RootRoute.HabitEventRecordsDetails> {
                        HabitEventRecordsDetailsScreen(it.habitId)
                    }
                    entry<RootRoute.HabitWidgetPin> {
                        HabitWidgetPinScreen(
                            onDone = { navBackStack.removeLastOrNull() },
                            onCancel = { navBackStack.removeLastOrNull() },
                            onOpenPremium = { navBackStack.push(RootRoute.Paywall) },
                        )
                    }
                    entry<RootRoute.HabitWidgetPremium> {
                        HabitWidgetPremiumScreen()
                    }
                },
            )
        }
    }
}
