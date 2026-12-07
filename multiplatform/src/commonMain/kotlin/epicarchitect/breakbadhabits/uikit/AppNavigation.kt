@file:Suppress("MagicNumber")

package epicarchitect.breakbadhabits.uikit

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith

fun appNavTransition() = fadeIn(tween(160)) togetherWith fadeOut(tween(120))
