package epicarchitect.breakbadhabits.uikit

import android.view.RoundedCorner
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
internal actual fun bottomDisplayCornerRadius(): Dp {
    val view = LocalView.current
    val density = LocalDensity.current
    var radiusPx by remember(view) {
        mutableFloatStateOf(view.bottomRoundedCornerRadiusPx())
    }
    DisposableEffect(view) {
        val listener = View.OnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
            radiusPx = view.bottomRoundedCornerRadiusPx()
        }
        view.addOnLayoutChangeListener(listener)
        onDispose {
            view.removeOnLayoutChangeListener(listener)
        }
    }
    return with(density) { radiusPx.toDp() }
}

@Composable
internal actual fun displayCornerRadius(): Dp {
    val view = LocalView.current
    val density = LocalDensity.current
    val display = view.display ?: return 0.dp
    val radiusPx = listOf(
        RoundedCorner.POSITION_TOP_LEFT,
        RoundedCorner.POSITION_TOP_RIGHT,
        RoundedCorner.POSITION_BOTTOM_LEFT,
        RoundedCorner.POSITION_BOTTOM_RIGHT,
    ).maxOf { display.getRoundedCorner(it)?.radius ?: 0 }
    return with(density) { radiusPx.toDp() }
}

private fun View.bottomRoundedCornerRadiusPx(): Float {
    val insets = rootWindowInsets ?: return 0f
    val left = insets.getRoundedCorner(RoundedCorner.POSITION_BOTTOM_LEFT)?.radius ?: 0
    val right = insets.getRoundedCorner(RoundedCorner.POSITION_BOTTOM_RIGHT)?.radius ?: 0
    return maxOf(a = left, b = right).toFloat()
}
