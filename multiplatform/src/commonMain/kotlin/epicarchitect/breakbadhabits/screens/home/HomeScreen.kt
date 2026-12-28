package epicarchitect.breakbadhabits.screens.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import epicarchitect.breakbadhabits.app.AppRoute
import epicarchitect.breakbadhabits.app.LocalNavBackStack
import epicarchitect.breakbadhabits.app.push
import epicarchitect.breakbadhabits.resources.Res
import epicarchitect.breakbadhabits.resources.home_empty_hint
import epicarchitect.breakbadhabits.resources.home_empty_title
import epicarchitect.breakbadhabits.uikit.AdaptiveContent
import epicarchitect.breakbadhabits.uikit.AdaptiveContentWidth
import epicarchitect.breakbadhabits.uikit.PreviewTheme
import epicarchitect.breakbadhabits.uikit.screenBottomPadding
import org.jetbrains.compose.resources.stringResource
import sh.calvin.reorderable.ReorderableLazyGridState
import sh.calvin.reorderable.rememberReorderableLazyGridState

@Composable
fun HomeScreen(modifier: Modifier = Modifier) {
    val navBackStack = LocalNavBackStack.current
    val state = rememberHomeScreenState() ?: return
    val lazyGridState = rememberLazyGridState()
    val reorderableState = rememberReorderableLazyGridState(lazyGridState) { from, to ->
        state.move(fromKey = from.key, toKey = to.key)
    }
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        HomeTopBar(
            showEmptyState = state.habits.isEmpty(),
            onAddHabit = {
                navBackStack.push(AppRoute.HabitEditing(habitId = null))
            },
            onOpenSettings = { navBackStack.push(AppRoute.Settings) },
        )
        HomeContent(
            state = state,
            lazyGridState = lazyGridState,
            reorderableState = reorderableState,
        )
    }
}

@Composable
private fun ColumnScope.HomeContent(
    state: HomeScreenState,
    lazyGridState: LazyGridState,
    reorderableState: ReorderableLazyGridState,
) {
    val navBackStack = LocalNavBackStack.current
    val layoutDirection = LocalLayoutDirection.current
    val safeDrawingInsets = WindowInsets.safeDrawing.asPaddingValues()
    val safeStart = safeDrawingInsets.calculateStartPadding(layoutDirection)
    val safeEnd = safeDrawingInsets.calculateEndPadding(layoutDirection)
    val screenBottom = screenBottomPadding(
        bottomPadding = 24.dp,
        horizontalPadding = 24.dp,
        contentWidth = AdaptiveContentWidth.Wide.maxWidth,
    )

    AdaptiveContent(
        modifier = Modifier.weight(1f),
        width = AdaptiveContentWidth.Wide,
    ) {
        if (state.habits.isEmpty()) {
            HomeEmptyState(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        start = 24.dp + safeStart,
                        end = 24.dp + safeEnd,
                        bottom = 24.dp + screenBottom,
                    ),
            )
        } else {
            HomeHabitGrid(
                state = state,
                lazyGridState = lazyGridState,
                reorderableState = reorderableState,
                onHabitClick = { habit ->
                    navBackStack.push(AppRoute.HabitDetails(habit.habit.id))
                },
            )
        }
    }
}

@Composable
private fun HomeEmptyState(modifier: Modifier = Modifier) {
    val glowColor = MaterialTheme.colorScheme.primary
    Box(
        modifier = modifier.drawWithCache {
            val glowRadius = minOf(a = size.minDimension * 0.55f, b = 180.dp.toPx())
            val center = Offset(x = size.width / 2f, y = size.height / 2f)
            val brush = Brush.radialGradient(
                colors = listOf(
                    glowColor.copy(alpha = 0.16f),
                    Color.Transparent,
                ),
                center = center,
                radius = glowRadius,
            )
            onDrawBehind {
                drawCircle(
                    brush = brush,
                    radius = glowRadius,
                    center = center,
                )
            }
        },
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier.widthIn(max = 320.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = stringResource(Res.string.home_empty_title),
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(14.dp))
            Text(
                text = stringResource(Res.string.home_empty_hint),
                modifier = Modifier.widthIn(max = 250.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Preview(locale = "en")
@Preview(locale = "ru")
@Preview(locale = "en", fontScale = 2f)
@Preview(locale = "ru", fontScale = 2f)
@Composable
private fun HomeEmptyStatePreview() {
    PreviewTheme {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
        ) {
            HomeEmptyState(modifier = Modifier.fillMaxSize())
        }
    }
}
