package epicarchitect.breakbadhabits.uikit

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.runtime.Composable
import androidx.navigation3.scene.Scene

@Composable
internal expect fun <T : Any> rememberPushSpec(): AnimatedContentTransitionScope<Scene<T>>.() -> ContentTransform

@Composable
internal expect fun <T : Any> rememberPopSpec(): AnimatedContentTransitionScope<Scene<T>>.() -> ContentTransform
