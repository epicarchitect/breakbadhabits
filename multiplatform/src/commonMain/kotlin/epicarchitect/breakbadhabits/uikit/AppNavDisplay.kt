package epicarchitect.breakbadhabits.uikit

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay

@Composable
internal fun <T : Any> AppNavDisplay(
    backStack: List<T>,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    entryProvider: (T) -> NavEntry<T>,
) {
    NavDisplay(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        backStack = backStack,
        onBack = onBack,
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberRetainedValuesNavEntryDecorator(),
        ),
        transitionSpec = {
            appNavTransition()
        },
        popTransitionSpec = {
            appNavPopTransition()
        },
        predictivePopTransitionSpec = {
            appNavPopTransition()
        },
        entryProvider = entryProvider,
    )
}
