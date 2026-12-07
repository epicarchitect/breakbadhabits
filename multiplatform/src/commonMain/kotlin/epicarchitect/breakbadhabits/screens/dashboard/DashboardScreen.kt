package epicarchitect.breakbadhabits.screens.dashboard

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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import epicarchitect.breakbadhabits.infrastructure.premiumStore
import epicarchitect.breakbadhabits.resources.Res
import epicarchitect.breakbadhabits.resources.dashboard_empty_hint
import epicarchitect.breakbadhabits.resources.dashboard_empty_title
import epicarchitect.breakbadhabits.screens.offers.isHabitLimitReached
import epicarchitect.breakbadhabits.screens.root.LocalNavBackStack
import epicarchitect.breakbadhabits.screens.root.RootRoute
import epicarchitect.breakbadhabits.screens.root.push
import epicarchitect.breakbadhabits.settings.orderedBy
import epicarchitect.breakbadhabits.settings.rememberAppSettings
import epicarchitect.breakbadhabits.uikit.AdaptiveContent
import epicarchitect.breakbadhabits.uikit.AdaptiveContentWidth
import epicarchitect.breakbadhabits.uikit.PreviewTheme
import kotlinx.collections.immutable.toImmutableList
import org.jetbrains.compose.resources.stringResource
import sh.calvin.reorderable.ReorderableLazyGridState
import sh.calvin.reorderable.rememberReorderableLazyGridState

@Composable
fun DashboardScreen(modifier: Modifier = Modifier) {
    val navBackStack = LocalNavBackStack.current
    val state = rememberDashboardScreenState()
    val premiumState by premiumStore.premiumState.collectAsState()
    val settings = rememberAppSettings()
    val coroutineScope = rememberCoroutineScope()
    val lazyGridState = rememberLazyGridState()
    val baseHabits = state?.habits.orEmpty().orderedBy(settings.habitOrder) {
        it.habit.id.toString()
    }
    val showEmptyState = state != null && baseHabits.isEmpty()
    val habitOrderState = rememberDashboardHabitOrderState(baseHabits.toImmutableList(), coroutineScope, settings)
    val reorderableState = rememberReorderableLazyGridState(lazyGridState) { from, to ->
        habitOrderState.move(from.key, to.key)
    }
    var showHabitLimitDialog by remember { mutableStateOf(false) }

    if (showHabitLimitDialog) {
        HabitLimitPremiumDialog(
            onDismiss = { showHabitLimitDialog = false },
            onOpenPremium = {
                showHabitLimitDialog = false
                navBackStack.push(RootRoute.Paywall)
            },
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        DashboardTopBar(
            showEmptyState = showEmptyState,
            onAddHabit = {
                if (
                    isHabitLimitReached(
                        habitOrderState.habits.size.toLong(),
                        premiumState,
                        premiumStore.purchasesAvailable,
                    )
                ) {
                    showHabitLimitDialog = true
                } else {
                    navBackStack.push(RootRoute.HabitEditing(habitId = null))
                }
            },
            onOpenSettings = { navBackStack.push(RootRoute.Settings) },
        )
        DashboardContent(
            state = state,
            habitOrderState = habitOrderState,
            lazyGridState = lazyGridState,
            reorderableState = reorderableState,
            showEmptyState = showEmptyState,
        )
    }
}

@Composable
private fun ColumnScope.DashboardContent(
    state: DashboardScreenState?,
    habitOrderState: DashboardHabitOrderState,
    lazyGridState: LazyGridState,
    reorderableState: ReorderableLazyGridState,
    showEmptyState: Boolean,
) {
    val navBackStack = LocalNavBackStack.current
    val layoutDirection = LocalLayoutDirection.current
    val safeDrawingInsets = WindowInsets.safeDrawing.asPaddingValues()
    val safeStart = safeDrawingInsets.calculateStartPadding(layoutDirection)
    val safeEnd = safeDrawingInsets.calculateEndPadding(layoutDirection)
    val navigationBarBottom = WindowInsets.navigationBars
        .asPaddingValues()
        .calculateBottomPadding()

    AdaptiveContent(
        modifier = Modifier.weight(1f),
        width = AdaptiveContentWidth.Wide,
    ) {
        when {
            state == null -> Box(Modifier.fillMaxSize())

            showEmptyState -> DashboardEmptyState(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        start = 24.dp + safeStart,
                        end = 24.dp + safeEnd,
                        bottom = 24.dp + navigationBarBottom,
                    ),
            )

            else -> DashboardHabitGrid(
                state = habitOrderState,
                lazyGridState = lazyGridState,
                reorderableState = reorderableState,
                onHabitClick = { habit ->
                    navBackStack.push(RootRoute.HabitDetails(habit.habit.id))
                },
                onOpenPaywall = { navBackStack.push(RootRoute.Paywall) },
            )
        }
    }
}

@Composable
private fun DashboardEmptyState(modifier: Modifier = Modifier) {
    val glowColor = MaterialTheme.colorScheme.primary
    Box(
        modifier = modifier.drawBehind {
            val glowRadius = minOf(size.minDimension * 0.55f, 180.dp.toPx())
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        glowColor.copy(alpha = 0.16f),
                        Color.Transparent,
                    ),
                    center = center,
                    radius = glowRadius,
                ),
                radius = glowRadius,
                center = center,
            )
        },
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier.widthIn(max = 320.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = stringResource(Res.string.dashboard_empty_title),
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(14.dp))
            Text(
                text = stringResource(Res.string.dashboard_empty_hint),
                modifier = Modifier.widthIn(max = 250.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Preview(widthDp = 360, heightDp = 700, name = "Dashboard empty")
@Preview(widthDp = 320, heightDp = 700, fontScale = 2f, name = "Dashboard empty 2x")
@Composable
private fun DashboardEmptyStatePreview() {
    PreviewTheme {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
        ) {
            DashboardEmptyState(modifier = Modifier.fillMaxSize())
        }
    }
}
