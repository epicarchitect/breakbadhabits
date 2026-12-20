@file:Suppress("MagicNumber")

package epicarchitect.breakbadhabits.screens.habits.eventRecords.details

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import epicarchitect.breakbadhabits.database.HabitEventRecord
import epicarchitect.breakbadhabits.datetime.toDateSet
import epicarchitect.breakbadhabits.datetime.toMonthOfYear
import epicarchitect.breakbadhabits.format.formatted
import epicarchitect.breakbadhabits.resources.Res
import epicarchitect.breakbadhabits.resources.habit_details_empty_title
import epicarchitect.breakbadhabits.screens.habits.eventRecords.editing.HabitEventRecordSheet
import epicarchitect.breakbadhabits.screens.root.LocalNavBackStack
import epicarchitect.breakbadhabits.uikit.AdaptiveContent
import epicarchitect.breakbadhabits.uikit.AdaptiveContentWidth
import epicarchitect.breakbadhabits.uikit.AppBackButton
import epicarchitect.breakbadhabits.uikit.AppTopBar
import epicarchitect.breakbadhabits.uikit.screenBottomPadding
import epicarchitect.calendar.compose.basis.config.LocalBasisEpicCalendarConfig
import epicarchitect.calendar.compose.basis.contains
import epicarchitect.calendar.compose.basis.state.LocalBasisEpicCalendarState
import epicarchitect.calendar.compose.pager.EpicCalendarPager
import epicarchitect.calendar.compose.ranges.drawEpicRanges
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource
import kotlin.uuid.Uuid

@Composable
fun HabitEventRecordsDetailsScreen(
    habitId: Uuid,
    modifier: Modifier = Modifier,
) {
    val state = rememberHabitEventRecordsDetailsScreenState(habitId)
    if (state != null) {
        val navBackStack = LocalNavBackStack.current
        var showCreation by rememberSaveable { mutableStateOf(false) }
        var editingRecordId by rememberSaveable { mutableStateOf<String?>(null) }
        val listState = rememberLazyListState()
        val rangeColor = MaterialTheme.colorScheme.primary

        AdaptiveContent(
            modifier = modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
            width = AdaptiveContentWidth.Wide,
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
            ) {
                HabitEventRecordsTopBar(
                    title = state.habit.name,
                    onBack = { navBackStack.removeLastOrNull() },
                    onAdd = { showCreation = true },
                )
                HabitEventRecordsCalendarCard(
                    state = state,
                    rangeColor = rangeColor,
                )
                HabitEventRecordsList(
                    state = state,
                    listState = listState,
                    onRecordClick = { editingRecordId = it.id.toString() },
                )
            }
        }

        if (showCreation) {
            HabitEventRecordSheet(
                habitId = habitId,
                eventRecordId = null,
                onDismiss = { showCreation = false },
            )
        }

        editingRecordId?.let { recordId ->
            HabitEventRecordSheet(
                habitId = habitId,
                eventRecordId = Uuid.parse(recordId),
                onDismiss = { editingRecordId = null },
            )
        }
    }
}

@Composable
private fun HabitEventRecordsTopBar(
    title: String,
    onBack: () -> Unit,
    onAdd: () -> Unit,
) {
    AppTopBar(
        title = title,
        navigationIcon = {
            AppBackButton(onClick = onBack)
        },
        actions = {
            IconButton(onClick = onAdd) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface,
                )
            }
        },
    )
}

@Composable
private fun HabitEventRecordsCalendarCard(
    state: HabitEventRecordsDetailsScreenState,
    rangeColor: Color,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                horizontal = 16.dp,
                vertical = 12.dp,
            ),
    ) {
        HabitEventRecordsMonthNavigation(state = state)
        val selectedDates = remember(state.calendarRanges) {
            state.calendarRanges.toDateSet()
        }
        EpicCalendarPager(
            pageModifier = {
                Modifier.drawEpicRanges(ranges = state.calendarRanges, color = rangeColor)
            },
            dayOfWeekContent = { dayOfWeek ->
                Text(
                    text = dayOfWeek.formatted(),
                    textAlign = TextAlign.Center,
                    color = LocalBasisEpicCalendarConfig.current.contentColor,
                )
            },
            dayOfMonthContent = { date ->
                HabitEventRecordsCalendarDay(
                    date = date,
                    selectedDates = selectedDates,
                )
            },
            state = state.calendarState,
        )
    }
}

@Composable
private fun HabitEventRecordsMonthNavigation(state: HabitEventRecordsDetailsScreenState) {
    val coroutineScope = rememberCoroutineScope()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        IconButton(
            onClick = {
                coroutineScope.launch {
                    state.calendarState.scrollMonths(-1)
                }
            },
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                contentDescription = null,
            )
        }
        Text(
            text = state.calendarState.currentMonth.toMonthOfYear().formatted(),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        IconButton(
            onClick = {
                coroutineScope.launch {
                    state.calendarState.scrollMonths(1)
                }
            },
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
            )
        }
    }
}

@Composable
private fun HabitEventRecordsCalendarDay(
    date: LocalDate,
    selectedDates: Set<LocalDate>,
) {
    val basisState = LocalBasisEpicCalendarState.current!!
    val isSelected = date in selectedDates
    Text(
        modifier = Modifier.alpha(
            if (date in basisState.currentMonth) {
                1.0f
            } else {
                0.5f
            },
        ),
        text = date.day.toString(),
        textAlign = TextAlign.Center,
        color = if (isSelected) {
            MaterialTheme.colorScheme.onPrimary
        } else {
            MaterialTheme.colorScheme.onSurface
        },
    )
}

@Composable
private fun HabitEventRecordsList(
    state: HabitEventRecordsDetailsScreenState,
    listState: LazyListState,
    onRecordClick: (HabitEventRecord) -> Unit,
) {
    val screenBottom = screenBottomPadding(
        bottomPadding = 24.dp,
        horizontalPadding = 16.dp,
        contentWidth = AdaptiveContentWidth.Wide.maxWidth,
    )

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            top = 12.dp,
            bottom = 24.dp + screenBottom,
        ),
    ) {
        if (state.currentMonthRecords.isEmpty()) {
            item {
                Text(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 32.dp, vertical = 24.dp),
                    text = stringResource(Res.string.habit_details_empty_title),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
        items(
            items = state.currentMonthRecords,
            key = { it.id.toString() },
            contentType = { "record" },
        ) {
            HabitRecordItem(
                item = it,
                onClick = { onRecordClick(it) },
            )
        }
    }
}
