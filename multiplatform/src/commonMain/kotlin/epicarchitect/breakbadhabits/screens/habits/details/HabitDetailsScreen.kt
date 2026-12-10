package epicarchitect.breakbadhabits.screens.habits.details

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import epicarchitect.breakbadhabits.habits.HabitIcons
import epicarchitect.breakbadhabits.habits.habitProgress
import epicarchitect.breakbadhabits.infrastructure.premiumStore
import epicarchitect.breakbadhabits.premium.PremiumState
import epicarchitect.breakbadhabits.screens.habits.eventRecords.editing.HabitEventRecordSheet
import epicarchitect.breakbadhabits.screens.offers.HistogramOfferCard
import epicarchitect.breakbadhabits.screens.offers.RiskMapOfferCard
import epicarchitect.breakbadhabits.screens.offers.rememberHistogramCanBeShown
import epicarchitect.breakbadhabits.screens.offers.rememberRiskMapCanBeShown
import epicarchitect.breakbadhabits.screens.root.LocalNavBackStack
import epicarchitect.breakbadhabits.screens.root.RootRoute
import epicarchitect.breakbadhabits.screens.root.push
import epicarchitect.breakbadhabits.uikit.AdaptiveContent
import epicarchitect.breakbadhabits.uikit.AppBackButton
import epicarchitect.breakbadhabits.uikit.AppTopBar
import epicarchitect.breakbadhabits.uikit.navigationBarsBottomPadding
import kotlin.uuid.Uuid

@Composable
fun HabitDetailsScreen(
    habitId: Uuid,
    modifier: Modifier = Modifier,
) {
    val state = rememberHabitDetailsScreenState(habitId)
    val navBackStack = LocalNavBackStack.current
    val premiumState by premiumStore.premiumState.collectAsState()
    val riskMapCanBeShown = rememberRiskMapCanBeShown()
    val histogramCanBeShown = rememberHistogramCanBeShown()
    var showCreation by rememberSaveable { mutableStateOf(false) }

    if (state != null) {
        Box(
            modifier = modifier.fillMaxSize(),
        ) {
            if (state.habitEventRecords.isEmpty()) {
                HabitDetailsEmptyContent(
                    state = state,
                    onBack = { navBackStack.removeLastOrNull() },
                    onEdit = { navBackStack.push(RootRoute.HabitEditing(habitId)) },
                    onRecordSlip = { showCreation = true },
                )
            } else if (habitDetailsContentReady(
                    premiumState = premiumState,
                    riskMapCanBeShown = riskMapCanBeShown,
                    histogramCanBeShown = histogramCanBeShown,
                )
            ) {
                HabitDetailsRecordsContent(
                    state = state,
                    isPremium = premiumState is PremiumState.Active,
                    riskMapCanBeShown = riskMapCanBeShown == true,
                    histogramCanBeShown = histogramCanBeShown == true,
                    onBack = { navBackStack.removeLastOrNull() },
                    onEdit = { navBackStack.push(RootRoute.HabitEditing(habitId)) },
                    onRecordSlip = { showCreation = true },
                    onOpenPaywall = { navBackStack.push(RootRoute.Paywall) },
                )
            }
            if (showCreation) {
                HabitEventRecordSheet(
                    habitId = habitId,
                    eventRecordId = null,
                    onDismiss = { showCreation = false },
                )
            }
        }
    }
}

@Composable
private fun HabitDetailsEmptyContent(
    state: HabitDetailsScreenState,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onRecordSlip: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .navigationBarsPadding(),
    ) {
        HabitDetailsTopBar(
            title = state.habit.name,
            titleIcon = HabitIcons.getById(state.habit.iconId).imageVector,
            onBack = onBack,
            onEdit = onEdit,
        )
        AdaptiveContent(
            modifier = Modifier.weight(1f),
        ) {
            HabitDetailsEmptyState(
                modifier = Modifier.fillMaxSize(),
                onRecordSlip = onRecordSlip,
            )
        }
    }
}

@Composable
private fun HabitDetailsRecordsContent(
    state: HabitDetailsScreenState,
    isPremium: Boolean,
    riskMapCanBeShown: Boolean,
    histogramCanBeShown: Boolean,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onRecordSlip: () -> Unit,
    onOpenPaywall: () -> Unit,
) {
    val navigationBarBottom = navigationBarsBottomPadding()
    val listState = rememberLazyListState()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(
            bottom = navigationBarBottom,
        ),
        state = listState,
    ) {
        item(key = "top_bar") {
            HabitDetailsTopBar(
                title = state.habit.name,
                titleIcon = HabitIcons.getById(state.habit.iconId).imageVector,
                onBack = onBack,
                onEdit = onEdit,
            )
        }
        item(key = "content") {
            HabitDetailsRecordsBody(
                state = state,
                isPremium = isPremium,
                riskMapCanBeShown = riskMapCanBeShown,
                histogramCanBeShown = histogramCanBeShown,
                onRecordSlip = onRecordSlip,
                onOpenPaywall = onOpenPaywall,
            )
        }
    }
}

internal fun habitDetailsContentReady(
    premiumState: PremiumState,
    riskMapCanBeShown: Boolean?,
    histogramCanBeShown: Boolean?,
) = premiumState != PremiumState.Loading && riskMapCanBeShown != null && histogramCanBeShown != null

@Composable
private fun HabitDetailsRecordsBody(
    state: HabitDetailsScreenState,
    isPremium: Boolean,
    riskMapCanBeShown: Boolean,
    histogramCanBeShown: Boolean,
    onRecordSlip: () -> Unit,
    onOpenPaywall: () -> Unit,
) {
    AdaptiveContent {
        Column(
            modifier = Modifier.fillMaxWidth(),
        ) {
            Spacer(Modifier.height(12.dp))

            state.abstinence?.let { abstinence ->
                HabitStageCard(
                    progress = habitProgress(abstinence),
                    duration = abstinence,
                    onRecordSlip = onRecordSlip,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                )
                Spacer(Modifier.height(12.dp))
            }

            HabitDetailsCalendarCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                state = state,
            )
            Spacer(Modifier.height(12.dp))

            val riskMap = state.riskMap
            if (riskMap != null) {
                HabitDetailsRiskMapSection(
                    riskMap = riskMap,
                    isPremium = isPremium,
                    offerCanBeShown = riskMapCanBeShown,
                    onOpenPaywall = onOpenPaywall,
                )
            }
            if (state.abstinenceHistogramValues.size > 2) {
                HabitDetailsHistogramSection(
                    state = state,
                    isPremium = isPremium,
                    offerCanBeShown = histogramCanBeShown,
                    onOpenPaywall = onOpenPaywall,
                )
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun ColumnScope.HabitDetailsRiskMapSection(
    riskMap: HabitRiskMapData,
    isPremium: Boolean,
    offerCanBeShown: Boolean,
    onOpenPaywall: () -> Unit,
) {
    if (isPremium) {
        HabitDetailsRiskMapCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            riskMap = riskMap,
        )
        Spacer(Modifier.height(12.dp))
    } else if (offerCanBeShown) {
        RiskMapOfferCard(
            onClick = onOpenPaywall,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
        )
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun ColumnScope.HabitDetailsHistogramSection(
    state: HabitDetailsScreenState,
    isPremium: Boolean,
    offerCanBeShown: Boolean,
    onOpenPaywall: () -> Unit,
) {
    if (isPremium) {
        HabitDetailsHistogramCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            state = state,
        )
        Spacer(Modifier.height(12.dp))
    } else if (offerCanBeShown) {
        HistogramOfferCard(
            onClick = onOpenPaywall,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
        )
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun HabitDetailsTopBar(
    title: String,
    titleIcon: ImageVector,
    onBack: () -> Unit,
    onEdit: () -> Unit,
) {
    AppTopBar(
        title = title,
        titleIcon = titleIcon,
        navigationIcon = {
            AppBackButton(onClick = onBack)
        },
        actions = {
            IconButton(onClick = onEdit) {
                Icon(
                    imageVector = Icons.Filled.Settings,
                    contentDescription = null,
                )
            }
        },
    )
}
