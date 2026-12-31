package epicarchitect.breakbadhabits.uikit

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

@Composable
internal expect fun rememberPredictiveBackTransform(
    gestures: AppNavGestures,
    entryKey: Any,
): Modifier
