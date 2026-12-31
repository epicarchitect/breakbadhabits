package epicarchitect.breakbadhabits.screens.habits.eventRecords.editing

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.computedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import epicarchitect.breakbadhabits.database.Habit
import epicarchitect.breakbadhabits.database.HabitEventRecord
import epicarchitect.breakbadhabits.habits.HabitsRules
import epicarchitect.breakbadhabits.infrastructure.AppDatabase
import epicarchitect.breakbadhabits.infrastructure.AppTimeZone
import epicarchitect.breakbadhabits.infrastructure.rememberTicksState
import epicarchitect.breakbadhabits.resources.Res
import epicarchitect.breakbadhabits.resources.event_duration_error_future
import epicarchitect.breakbadhabits.resources.event_duration_error_zero
import epicarchitect.breakbadhabits.resources.event_record_editing_title_editing
import epicarchitect.breakbadhabits.resources.event_record_editing_title_new
import epicarchitect.breakbadhabits.resources.event_record_save_short
import epicarchitect.breakbadhabits.screens.habits.details.previewHabitState
import epicarchitect.breakbadhabits.uikit.AppModalBottomSheet
import epicarchitect.breakbadhabits.uikit.AsyncAction
import epicarchitect.breakbadhabits.uikit.Dialog
import epicarchitect.breakbadhabits.uikit.PreviewTheme
import epicarchitect.breakbadhabits.uikit.rememberAppModalBottomSheetState
import epicarchitect.breakbadhabits.uikit.rememberAsyncAction
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant
import kotlin.uuid.Uuid

@Composable
fun HabitEventRecordSheet(
    habitId: Uuid,
    eventRecordId: Uuid?,
    onDismiss: () -> Unit,
) {
    val state = rememberHabitEventRecordEditingState(
        eventRecordId = eventRecordId,
        habitId = habitId,
    )
    if (state != null) {
        val sheetState = rememberAppModalBottomSheetState()
        val saveAction = rememberAsyncAction {
            val comment = state.comment.trim().take(HabitsRules.MaxEventCommentLength)
            AppDatabase.habitEventRecordsDao.save(
                HabitEventRecord(
                    id = state.initialRecord?.id ?: Uuid.generateV7(),
                    habitId = state.habit.id,
                    startTime = state.timeRange.start,
                    endTime = state.timeRange.endInclusive,
                    eventCount = state.eventCount,
                    comment = comment,
                ),
            )
            sheetState.dismiss()
        }
        AppModalBottomSheet(
            state = sheetState,
            onDismissRequest = onDismiss,
        ) {
            HabitEventRecordSheetContent(
                state = state,
                timeZone = AppTimeZone,
                saveAction = saveAction,
                onDismiss = sheetState::dismiss,
            )
        }
    }
}

@Composable
internal fun HabitEventRecordSheetContent(
    state: HabitEventRecordEditingScreenState,
    timeZone: TimeZone,
    saveAction: AsyncAction,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val currentTime by rememberTicksState()
    val startLocal = state.timeRange.start.toLocalDateTime(timeZone)
    val today by remember(timeZone) {
        computedStateOf {
            currentTime
            Clock.System.now().toLocalDateTime(timeZone).date
        }
    }
    val timeRangeError by remember(state) {
        computedStateOf {
            currentTime
            val now = Clock.System.now()
            now < state.timeRange.start || now < state.timeRange.endInclusive
        }
    }
    val title = stringResource(
        if (state.initialRecord == null) {
            Res.string.event_record_editing_title_new
        } else {
            Res.string.event_record_editing_title_editing
        },
    )
    val saveText = stringResource(Res.string.event_record_save_short)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .imePadding()
            .padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 24.dp),
    ) {
        HabitEventRecordHeader(
            title = title,
            saveText = saveText,
            saveEnabled = !saveAction.isRunning && !timeRangeError,
            onSave = { saveAction() },
        )
        HabitEventRecordCountInput(state)
        HabitEventRecordDateTimeSection(
            state = state,
            timeZone = timeZone,
            startLocal = startLocal,
            today = today,
            timeRangeError = timeRangeError,
        )
        HabitEventDurationArea(
            state = state,
            timeZone = timeZone,
        )
        HabitEventNoteSection(
            state = state,
            maxCommentLength = HabitsRules.MaxEventCommentLength,
        )
        Spacer(Modifier.height(16.dp))
        HabitEventRecordDeleteSection(
            recordId = state.initialRecord?.id,
            onDelete = onDismiss,
        )
    }
}

@Composable
private fun HabitEventDurationArea(
    state: HabitEventRecordEditingScreenState,
    timeZone: TimeZone,
) {
    var showCustomDurationDialog by rememberSaveable { mutableStateOf(false) }
    val currentTime by rememberTicksState()
    val showDurationSection by remember(state) {
        computedStateOf {
            currentTime
            val now = Clock.System.now()
            state.timeRange.endInclusive - state.timeRange.start > Duration.ZERO ||
                state.timeRange.start <= now - 10.minutes
        }
    }

    Column {
        if (showDurationSection) {
            HabitEventDurationSection(
                state = state,
                onCustomDurationClick = { showCustomDurationDialog = true },
            )
        }
        if (showCustomDurationDialog) {
            HabitEventCustomDurationDialog(
                start = state.timeRange.start,
                currentDuration = state.timeRange.endInclusive - state.timeRange.start,
                timeZone = timeZone,
                onDismiss = { showCustomDurationDialog = false },
                onConfirm = { range ->
                    state.timeRange = range
                    showCustomDurationDialog = false
                },
            )
        }
    }
}

@Composable
internal fun HabitEventCustomDurationDialog(
    start: Instant,
    currentDuration: Duration,
    timeZone: TimeZone,
    onDismiss: () -> Unit,
    onConfirm: (ClosedRange<Instant>) -> Unit,
) {
    val currentTime by rememberTicksState()
    val initialMinutes = remember(start, currentDuration) {
        customDurationInitialMinutes(
            currentDuration = currentDuration,
            maxDuration = (Clock.System.now() - start).coerceAtLeast(Duration.ZERO),
        )
    }
    var daysText by rememberSaveable { mutableStateOf((initialMinutes / 1440).toString()) }
    var hoursText by rememberSaveable { mutableStateOf(((initialMinutes % 1440) / 60).toString()) }
    var minutesText by rememberSaveable { mutableStateOf((initialMinutes % 60).toString()) }
    var doneAttempted by rememberSaveable { mutableStateOf(false) }
    val zeroError = stringResource(Res.string.event_duration_error_zero)
    val futureError = stringResource(Res.string.event_duration_error_future)
    val durationMinutes = customDurationMinutes(
        daysText = daysText,
        hoursText = hoursText,
        minutesText = minutesText,
    )
    val validation by remember(start, durationMinutes) {
        computedStateOf {
            currentTime
            validateCustomDuration(
                start = start,
                durationMinutes = durationMinutes,
                now = Clock.System.now(),
            )
        }
    }
    val showDays by remember(start) {
        computedStateOf {
            currentTime
            Clock.System.now() - start >= 1.days
        }
    }
    val showHours by remember(start) {
        computedStateOf {
            currentTime
            Clock.System.now() - start >= 1.hours
        }
    }
    val errorText = if (doneAttempted) {
        when (validation) {
            CustomDurationValidation.Zero -> zeroError
            CustomDurationValidation.Future -> futureError
            is CustomDurationValidation.Valid -> null
        }
    } else {
        null
    }

    Dialog(onDismiss = onDismiss) {
        CustomDurationDialogBody(
            fields = CustomDurationFields(
                daysText = daysText,
                hoursText = hoursText,
                minutesText = minutesText,
                showDays = showDays,
                showHours = showHours,
            ),
            start = start,
            timeZone = timeZone,
            durationMinutes = durationMinutes,
            errorText = errorText,
            onFieldsChange = { fields ->
                daysText = fields.daysText
                hoursText = fields.hoursText
                minutesText = fields.minutesText
            },
            onDismiss = onDismiss,
            onDone = {
                val freshValidation = validateCustomDuration(
                    start = start,
                    durationMinutes = durationMinutes,
                    now = Clock.System.now(),
                )
                when (freshValidation) {
                    is CustomDurationValidation.Valid -> onConfirm(freshValidation.range)
                    else -> doneAttempted = true
                }
            },
        )
    }
}

internal sealed interface CustomDurationValidation {
    data class Valid(val range: ClosedRange<Instant>) : CustomDurationValidation
    data object Zero : CustomDurationValidation
    data object Future : CustomDurationValidation
}

internal fun validateCustomDuration(
    start: Instant,
    durationMinutes: Int,
    now: Instant,
): CustomDurationValidation {
    val range = start..(start + durationMinutes.minutes)
    return when {
        durationMinutes <= 0 -> CustomDurationValidation.Zero
        range.endInclusive > now -> CustomDurationValidation.Future
        else -> CustomDurationValidation.Valid(range)
    }
}

@Preview(locale = "en")
@Preview(locale = "ru")
@Composable
private fun HabitEventRecordSheetPreview() {
    PreviewTheme {
        val now = Clock.System.now()
        val state = remember {
            HabitEventRecordEditingScreenState(
                initialRecord = null,
                habit = Habit(
                    id = Uuid.random(),
                    name = "Smoking",
                    iconId = 0,
                ),
                defaultTimeRange = now..now,
            )
        }
        HabitEventRecordSheetContent(
            state = state,
            timeZone = TimeZone.UTC,
            saveAction = PreviewIdleAsyncAction,
            onDismiss = {},
        )
    }
}

@Preview(locale = "en")
@Preview(locale = "ru")
@Composable
private fun HabitEventRecordSheetEditingPreview() {
    PreviewTheme {
        val preview = previewHabitState()
        val record = preview.habitEventRecords.first()
        val state = remember {
            HabitEventRecordEditingScreenState(
                initialRecord = record,
                habit = preview.habit,
                defaultTimeRange = record.startTime..record.endTime,
            ).apply {
                eventCount = 4
            }
        }
        HabitEventRecordSheetContent(
            state = state,
            timeZone = TimeZone.UTC,
            saveAction = PreviewIdleAsyncAction,
            onDismiss = {},
        )
    }
}

@Preview(locale = "en")
@Preview(locale = "ru")
@Composable
private fun HabitEventRecordSheetSavingPreview() {
    PreviewTheme {
        val now = Clock.System.now()
        val state = remember {
            HabitEventRecordEditingScreenState(
                initialRecord = null,
                habit = Habit(
                    id = Uuid.random(),
                    name = "Smoking",
                    iconId = 0,
                ),
                defaultTimeRange = now..now,
            )
        }
        HabitEventRecordSheetContent(
            state = state,
            timeZone = TimeZone.UTC,
            saveAction = PreviewRunningAsyncAction,
            onDismiss = {},
        )
    }
}

@Preview(locale = "en")
@Preview(locale = "ru")
@Composable
private fun HabitEventCustomDurationDialogPreview() {
    PreviewTheme {
        val start = Clock.System.now()
        HabitEventCustomDurationDialog(
            start = start,
            currentDuration = 30.minutes,
            timeZone = TimeZone.UTC,
            onDismiss = {},
            onConfirm = {},
        )
    }
}

@Preview(locale = "en")
@Preview(locale = "ru")
@Composable
private fun HabitEventCustomDurationDialogDaysPreview() {
    PreviewTheme {
        val start = Clock.System.now() - 2.days
        HabitEventCustomDurationDialog(
            start = start,
            currentDuration = 1.days + 2.hours,
            timeZone = TimeZone.UTC,
            onDismiss = {},
            onConfirm = {},
        )
    }
}

private object PreviewIdleAsyncAction : AsyncAction {
    override val isRunning = false
    override fun invoke() = Unit
}

private object PreviewRunningAsyncAction : AsyncAction {
    override val isRunning = true
    override fun invoke() = Unit
}
