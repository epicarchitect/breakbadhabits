package epicarchitect.breakbadhabits.uikit

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.sqrt

@Composable
fun screenBottomPadding(
    bottomPadding: Dp,
    horizontalPadding: Dp,
    contentWidth: Dp,
): Dp {
    val navigationBarsBottom = WindowInsets.navigationBars
        .asPaddingValues()
        .calculateBottomPadding()
    val cornerClearance = bottomCornerClearance(
        horizontalPadding = horizontalPadding,
        contentWidth = contentWidth,
    )
    return maxOf(a = navigationBarsBottom, b = cornerClearance - bottomPadding)
}

@Composable
fun roundedCornerBottomExtraPadding(
    bottomPadding: Dp,
    horizontalPadding: Dp,
    contentWidth: Dp,
): Dp {
    val navigationBarsBottom = WindowInsets.navigationBars
        .asPaddingValues()
        .calculateBottomPadding()
    val cornerClearance = bottomCornerClearance(
        horizontalPadding = horizontalPadding,
        contentWidth = contentWidth,
    )
    return (cornerClearance - navigationBarsBottom - bottomPadding).coerceAtLeast(0.dp)
}

@Composable
private fun bottomCornerClearance(
    horizontalPadding: Dp,
    contentWidth: Dp,
): Dp {
    val density = LocalDensity.current
    val windowWidth = with(density) { LocalWindowInfo.current.containerSize.width.toDp() }
    val contentMargin = (windowWidth - minOf(a = windowWidth, b = contentWidth)) / 2 + horizontalPadding
    return roundedCornerBottomClearance(
        cornerRadius = bottomDisplayCornerRadius(),
        horizontalPadding = contentMargin,
    )
}

internal fun roundedCornerBottomClearance(
    cornerRadius: Dp,
    horizontalPadding: Dp,
): Dp {
    if (cornerRadius <= horizontalPadding) return 0.dp
    val radius = cornerRadius.value
    val horizontal = horizontalPadding.value
    val distanceToCornerCenter = sqrt(
        radius * radius - (radius - horizontal) * (radius - horizontal),
    )
    return (radius - distanceToCornerCenter).dp
}

@Composable
internal expect fun bottomDisplayCornerRadius(): Dp
