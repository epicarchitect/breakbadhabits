@file:Suppress("MagicNumber")

package epicarchitect.breakbadhabits.uikit

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.gestures.PressGestureScope
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull

@Composable
fun CountInputChip(
    count: Int,
    onCountChange: (Int) -> Unit,
    label: @Composable (Int) -> String,
    modifier: Modifier = Modifier,
) {
    val chipShape = InputChipDefaults.shape
    val chipHeight = InputChipDefaults.Height
    Surface(
        modifier = modifier.padding(vertical = 8.dp),
        shape = chipShape,
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
    ) {
        Row(
            modifier = Modifier.heightIn(min = chipHeight),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RepeatClickBox(
                enabled = count > 1,
                shape = chipShape,
                onStep = { onCountChange(count - 1) },
                modifier = Modifier.size(width = 32.dp, height = chipHeight),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.Remove,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer.copy(
                        alpha = if (count > 1) 1f else 0.38f,
                    ),
                    modifier = Modifier.size(16.dp),
                )
            }
            Text(
                modifier = Modifier.padding(horizontal = 4.dp),
                text = label(count),
                style = MaterialTheme.typography.labelLarge,
            )
            RepeatClickBox(
                enabled = count < Int.MAX_VALUE,
                shape = chipShape,
                onStep = { onCountChange(count + 1) },
                modifier = Modifier.size(width = 32.dp, height = chipHeight),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer.copy(
                        alpha = if (count < Int.MAX_VALUE) 1f else 0.38f,
                    ),
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

@Composable
private fun RepeatClickBox(
    enabled: Boolean,
    shape: Shape,
    onStep: () -> Unit,
    contentAlignment: Alignment,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val currentOnStep by rememberUpdatedState(onStep)
    val indication = LocalIndication.current

    Box(
        modifier = modifier
            .clip(shape)
            .semantics {
                role = Role.Button
                if (enabled) {
                    onClick {
                        currentOnStep()
                        true
                    }
                }
            }
            .indication(interactionSource = interactionSource, indication = indication)
            .repeatClickGesture(
                enabled = enabled,
                interactionSource = interactionSource,
                onStep = { currentOnStep() },
            ),
        contentAlignment = contentAlignment,
    ) {
        content()
    }
}

private fun Modifier.repeatClickGesture(
    enabled: Boolean,
    interactionSource: MutableInteractionSource,
    onStep: () -> Unit,
) = pointerInput(enabled) {
    if (!enabled) return@pointerInput
    val longPressTimeout = viewConfiguration.longPressTimeoutMillis
    detectTapGestures(
        onPress = { offset ->
            val press = PressInteraction.Press(offset)
            interactionSource.emit(press)
            onStep()
            val released = awaitPressRelease(
                longPressTimeoutMillis = longPressTimeout,
                onStep = onStep,
            )
            interactionSource.emit(
                if (released) {
                    PressInteraction.Release(press)
                } else {
                    PressInteraction.Cancel(press)
                },
            )
        },
    )
}

private suspend fun PressGestureScope.awaitPressRelease(
    longPressTimeoutMillis: Long,
    onStep: () -> Unit,
): Boolean {
    val release = coroutineScope {
        async { tryAwaitRelease() }
    }
    val earlyRelease = withTimeoutOrNull(longPressTimeoutMillis) {
        release.await()
    }
    if (earlyRelease != null) return earlyRelease

    while (!release.isCompleted) {
        onStep()
        delay(80)
    }
    return release.await()
}

@Preview(widthDp = 200, heightDp = 80, name = "CountInputChip")
@Composable
private fun CountInputChipPreview() {
    PreviewTheme {
        CountInputChip(
            count = 4,
            onCountChange = {},
            label = { count -> "$count times" },
        )
    }
}

@Preview(widthDp = 200, heightDp = 80, name = "CountInputChip minimum")
@Composable
private fun CountInputChipMinimumPreview() {
    PreviewTheme {
        CountInputChip(
            count = 1,
            onCountChange = {},
            label = { count -> "$count time" },
        )
    }
}
