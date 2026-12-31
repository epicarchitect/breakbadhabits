package epicarchitect.breakbadhabits.uikit

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.runtime.Composable
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.scene.Scene

internal typealias PredictivePopSpec = AnimatedContentTransitionScope<Scene<NavKey>>.(Int) -> ContentTransform

@Composable
internal expect fun rememberPushSpec(): AnimatedContentTransitionScope<Scene<NavKey>>.() -> ContentTransform

@Composable
internal expect fun rememberPopSpec(): AnimatedContentTransitionScope<Scene<NavKey>>.() -> ContentTransform

@Composable
internal expect fun rememberPredictivePopSpec(): PredictivePopSpec
