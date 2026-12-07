package epicarchitect.breakbadhabits.screens.dashboard

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridItemScope
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.dp
import androidx.window.core.layout.WindowSizeClass
import epicarchitect.breakbadhabits.appupdate.AppUpdateOfferCard
import epicarchitect.breakbadhabits.database.HabitWithLastEvent
import epicarchitect.breakbadhabits.infrastructure.appUpdateHandler
import epicarchitect.breakbadhabits.screens.offers.AnalyticsOfferCard
import epicarchitect.breakbadhabits.screens.offers.HabitLimitOfferCard
import epicarchitect.breakbadhabits.screens.offers.rememberAnalyticsOfferCanBeShown
import epicarchitect.breakbadhabits.screens.offers.rememberHabitLimitOfferCanBeShown
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.ReorderableLazyGridState

@Composable
internal fun DashboardHabitGrid(
    state: DashboardHabitOrderState,
    lazyGridState: LazyGridState,
    reorderableState: ReorderableLazyGridState,
    onHabitClick: (HabitWithLastEvent) -> Unit,
    onOpenPaywall: () -> Unit,
) {
    val isWide = currentWindowAdaptiveInfoV2().windowSizeClass
        .isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND)
    val layoutDirection = LocalLayoutDirection.current
    val safeDrawingInsets = WindowInsets.safeDrawing.asPaddingValues()
    val safeStart = safeDrawingInsets.calculateStartPadding(layoutDirection)
    val safeEnd = safeDrawingInsets.calculateEndPadding(layoutDirection)
    val navigationBarBottom = WindowInsets.navigationBars
        .asPaddingValues()
        .calculateBottomPadding()
    val analyticsOfferCanBeShown = rememberAnalyticsOfferCanBeShown()
    val habitLimitOfferCanBeShown = rememberHabitLimitOfferCanBeShown()
    val appUpdateCanBeShown by appUpdateHandler.updateAvailable.collectAsState()

    LazyVerticalGrid(
        columns = GridCells.Fixed(if (isWide) 2 else 1),
        modifier = Modifier.fillMaxSize(),
        state = lazyGridState,
        contentPadding = PaddingValues(
            start = 16.dp + safeStart,
            end = 16.dp + safeEnd,
            bottom = 24.dp + navigationBarBottom,
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        overscrollEffect = null,
    ) {
        dashboardOfferItem(
            habitLimitOfferCanBeShown = habitLimitOfferCanBeShown,
            analyticsOfferCanBeShown = analyticsOfferCanBeShown,
            appUpdateCanBeShown = appUpdateCanBeShown,
            onOpenPaywall = onOpenPaywall,
        )
        items(
            items = state.habits,
            key = { habit -> habit.habit.id.toString() },
        ) { habit ->
            DashboardHabitGridItem(
                habit = habit,
                state = state,
                reorderableState = reorderableState,
                onHabitClick = onHabitClick,
            )
        }
    }
}

@Composable
private fun LazyGridItemScope.DashboardHabitGridItem(
    habit: HabitWithLastEvent,
    state: DashboardHabitOrderState,
    reorderableState: ReorderableLazyGridState,
    onHabitClick: (HabitWithLastEvent) -> Unit,
) {
    val key = habit.habit.id.toString()
    ReorderableItem(
        state = reorderableState,
        key = key,
    ) { isDragging ->
        val interactionSource = remember { MutableInteractionSource() }
        val scale by animateFloatAsState(
            targetValue = if (isDragging) 1.025f else 1f,
            label = "habitCardScale",
        )
        val elevation by animateDpAsState(
            targetValue = if (isDragging) 8.dp else 0.dp,
            label = "habitCardElevation",
        )
        HabitCard(
            habitWithLastEvent = habit,
            interactionSource = interactionSource,
            modifier = Modifier
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .shadow(
                    elevation = elevation,
                    shape = MaterialTheme.shapes.medium,
                ),
            dragHandleModifier = Modifier.longPressDraggableHandle(
                interactionSource = interactionSource,
                onDragStarted = {
                    state.onDragStarted()
                },
                onDragStopped = {
                    state.onDragStopped()
                },
            ),
            onClick = {
                if (state.suppressClick.not()) {
                    onHabitClick(habit)
                }
            },
        )
    }
}

private fun LazyGridScope.dashboardOfferItem(
    habitLimitOfferCanBeShown: Boolean,
    analyticsOfferCanBeShown: Boolean,
    appUpdateCanBeShown: Boolean,
    onOpenPaywall: () -> Unit,
) {
    if (habitLimitOfferCanBeShown) {
        item(
            key = "habit_limit_offer",
            span = { GridItemSpan(maxLineSpan) },
        ) {
            HabitLimitOfferCard(
                modifier = Modifier.fillMaxWidth(),
                onClick = onOpenPaywall,
            )
        }
    } else if (analyticsOfferCanBeShown) {
        item(
            key = "analytics_offer",
            span = { GridItemSpan(maxLineSpan) },
        ) {
            AnalyticsOfferCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
            )
        }
    } else if (appUpdateCanBeShown) {
        item(
            key = "app_update_offer",
            span = { GridItemSpan(maxLineSpan) },
        ) {
            AppUpdateOfferCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
            )
        }
    }
}
