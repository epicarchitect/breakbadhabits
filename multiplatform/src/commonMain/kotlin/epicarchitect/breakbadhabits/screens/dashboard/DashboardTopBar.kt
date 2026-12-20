package epicarchitect.breakbadhabits.screens.dashboard

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import epicarchitect.breakbadhabits.resources.Res
import epicarchitect.breakbadhabits.resources.app_name
import epicarchitect.breakbadhabits.uikit.AppTopBar
import epicarchitect.breakbadhabits.uikit.PreviewTheme
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun DashboardTopBar(
    showEmptyState: Boolean,
    onAddHabit: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AppTopBar(
        title = stringResource(Res.string.app_name),
        modifier = modifier,
        navigationIcon = {
            val addButtonModifier = if (showEmptyState) {
                val progress = rememberHabitPulseProgress()
                Modifier
                    .size(48.dp)
                    .addHabitPulse(
                        progress = progress,
                        color = MaterialTheme.colorScheme.primary,
                    )
            } else {
                Modifier.size(48.dp)
            }
            IconButton(
                modifier = addButtonModifier,
                onClick = onAddHabit,
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = null,
                    tint = if (showEmptyState) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                )
            }
        },
        actions = {
            IconButton(
                modifier = Modifier.size(48.dp),
                onClick = onOpenSettings,
            ) {
                Icon(
                    imageVector = Icons.Filled.Person,
                    contentDescription = null,
                    modifier = Modifier.size(22.dp),
                    tint = MaterialTheme.colorScheme.onSurface,
                )
            }
        },
    )
}

@Composable
private fun rememberHabitPulseProgress(): State<Float> {
    val transition = rememberInfiniteTransition(label = "addHabitPulse")
    val progress = transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = 2800,
                easing = LinearEasing,
            ),
            repeatMode = RepeatMode.Restart,
        ),
        label = "addHabitPulseProgress",
    )
    return progress
}

private fun Modifier.addHabitPulse(
    progress: State<Float>,
    color: Color,
): Modifier = drawBehind {
    val startRadius = 16.dp.toPx()
    val endRadius = 26.dp.toPx()
    repeat(2) { index ->
        val wave = (progress.value + index * 0.5f) % 1f
        drawCircle(
            color = color.copy(alpha = (1f - wave) * 0.55f),
            radius = startRadius + (endRadius - startRadius) * wave,
            center = center,
            style = Stroke(width = 1.5.dp.toPx()),
        )
    }
}

@Preview(locale = "en")
@Preview(locale = "ru")
@Composable
private fun DashboardTopBarPreview() {
    PreviewTheme {
        DashboardTopBar(
            showEmptyState = false,
            onAddHabit = {},
            onOpenSettings = {},
        )
    }
}
