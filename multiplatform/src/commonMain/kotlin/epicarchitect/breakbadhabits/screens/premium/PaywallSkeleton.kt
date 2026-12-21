package epicarchitect.breakbadhabits.screens.premium

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.dp

@Composable
internal fun PaywallCtaSkeleton() {
    SkeletonBlock(
        progressProvider = rememberPaywallShimmerProgress(),
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp),
        shape = MaterialTheme.shapes.extraLarge,
    )
}

@Composable
internal fun rememberPaywallShimmerProgress(): () -> Float {
    val transition = rememberInfiniteTransition(label = "paywallSkeleton")
    val progress = transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = 1300,
                easing = LinearEasing,
            ),
            repeatMode = RepeatMode.Restart,
        ),
        label = "paywallSkeletonProgress",
    )
    return { progress.value }
}

@Composable
internal fun SkeletonBlock(
    progressProvider: () -> Float,
    shape: Shape,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val base = scheme.onSurface.copy(alpha = 0.055f)
    val highlight = scheme.onSurface.copy(alpha = 0.12f)
    Box(
        modifier = modifier
            .clip(shape)
            .drawWithCache {
                val bandWidth = size.width * 0.9f
                val brush = Brush.horizontalGradient(
                    colors = listOf(base, highlight, base),
                    startX = 0f,
                    endX = bandWidth,
                )
                onDrawBehind {
                    val startX = -bandWidth + progressProvider() * (size.width + bandWidth * 2f)
                    translate(left = startX) {
                        drawRect(
                            brush = brush,
                            size = Size(width = bandWidth, height = size.height),
                        )
                    }
                }
            },
    )
}
