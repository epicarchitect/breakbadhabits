package epicarchitect.breakbadhabits.uikit

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.runtime.Composable
import androidx.navigation3.scene.Scene
import androidx.navigation3.ui.defaultPopTransitionSpec
import androidx.navigation3.ui.defaultTransitionSpec

@Composable
internal actual fun <T : Any> rememberPushSpec(): AnimatedContentTransitionScope<Scene<T>>.() -> ContentTransform =
    defaultTransitionSpec<T>()

@Composable
internal actual fun <T : Any> rememberPopSpec(): AnimatedContentTransitionScope<Scene<T>>.() -> ContentTransform =
    defaultPopTransitionSpec<T>()
