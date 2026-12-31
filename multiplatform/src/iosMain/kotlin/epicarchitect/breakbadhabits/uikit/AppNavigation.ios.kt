package epicarchitect.breakbadhabits.uikit

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.runtime.Composable
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.scene.Scene
import androidx.navigation3.ui.defaultPopTransitionSpec
import androidx.navigation3.ui.defaultPredictivePopTransitionSpec
import androidx.navigation3.ui.defaultTransitionSpec

@Composable
internal actual fun rememberPushSpec(): AnimatedContentTransitionScope<Scene<NavKey>>.() -> ContentTransform =
    defaultTransitionSpec<NavKey>()

@Composable
internal actual fun rememberPopSpec(): AnimatedContentTransitionScope<Scene<NavKey>>.() -> ContentTransform =
    defaultPopTransitionSpec<NavKey>()

@Composable
internal actual fun rememberPredictivePopSpec(): PredictivePopSpec = defaultPredictivePopTransitionSpec<NavKey>()

internal actual fun predictiveBackCommitDelayMillis(progress: Float): Int = 0
