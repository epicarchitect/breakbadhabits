package epicarchitect.breakbadhabits.screens.habits.widgets.creation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.savedstate.serialization.SavedStateConfiguration
import epicarchitect.breakbadhabits.app.LocalNavBackStack
import epicarchitect.breakbadhabits.screens.premium.PaywallScreen
import epicarchitect.breakbadhabits.uikit.AppNavDisplay
import epicarchitect.breakbadhabits.uikit.AppTheme
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.plus
import kotlinx.serialization.modules.polymorphic

@Serializable
private sealed interface WidgetCreationRoute : NavKey {
    @Serializable
    data class Config(val systemWidgetId: Int) : WidgetCreationRoute

    @Serializable
    data object Paywall : WidgetCreationRoute
}

@OptIn(ExperimentalSerializationApi::class)
private val widgetCreationSavedStateConfiguration = SavedStateConfiguration {
    serializersModule += SerializersModule {
        polymorphic(NavKey::class) {
            subclassesOfSealed<WidgetCreationRoute>()
        }
    }
}

@Composable
fun HabitsWidgetCreationHost(
    systemWidgetId: Int,
    onDone: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val navBackStack = rememberNavBackStack(
        widgetCreationSavedStateConfiguration,
        WidgetCreationRoute.Config(systemWidgetId),
    )

    AppTheme {
        CompositionLocalProvider(
            LocalNavBackStack provides navBackStack,
        ) {
            AppNavDisplay(
                modifier = modifier,
                backStack = navBackStack,
                onBack = {
                    if (navBackStack.size > 1) {
                        navBackStack.removeLastOrNull()
                    } else {
                        onCancel()
                    }
                },
                entryProvider = entryProvider {
                    entry<WidgetCreationRoute.Config> { route ->
                        HabitsWidgetConfigScreen(
                            systemWidgetId = route.systemWidgetId,
                            onDone = onDone,
                            onCancel = onCancel,
                            onOpenPremium = {
                                if (navBackStack.lastOrNull() !is WidgetCreationRoute.Paywall) {
                                    navBackStack.add(
                                        WidgetCreationRoute.Paywall,
                                    )
                                }
                            },
                        )
                    }
                    entry<WidgetCreationRoute.Paywall> {
                        PaywallScreen()
                    }
                },
            )
        }
    }
}
