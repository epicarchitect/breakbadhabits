package epicarchitect.breakbadhabits.screens.habits.eventRecords.editing

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import epicarchitect.breakbadhabits.database.Habit
import epicarchitect.breakbadhabits.format.formatted
import epicarchitect.breakbadhabits.format.formattedFull
import epicarchitect.breakbadhabits.habits.HabitEventCommentError
import epicarchitect.breakbadhabits.habits.HabitsRules
import epicarchitect.breakbadhabits.habits.checkHabitEventComment
import epicarchitect.breakbadhabits.habits.limitHabitEventComment
import epicarchitect.breakbadhabits.infrastructure.AppTimeZone
import epicarchitect.breakbadhabits.resources.Res
import epicarchitect.breakbadhabits.resources.cancel
import epicarchitect.breakbadhabits.resources.comment_error_too_long
import epicarchitect.breakbadhabits.resources.event_count_unit
import epicarchitect.breakbadhabits.resources.event_date_today
import epicarchitect.breakbadhabits.resources.event_duration_10_minutes
import epicarchitect.breakbadhabits.resources.event_duration_15_minutes
import epicarchitect.breakbadhabits.resources.event_duration_1_hour
import epicarchitect.breakbadhabits.resources.event_duration_2_hours
import epicarchitect.breakbadhabits.resources.event_duration_30_minutes
import epicarchitect.breakbadhabits.resources.event_duration_custom
import epicarchitect.breakbadhabits.resources.event_duration_days
import epicarchitect.breakbadhabits.resources.event_duration_done
import epicarchitect.breakbadhabits.resources.event_duration_error_future
import epicarchitect.breakbadhabits.resources.event_duration_error_zero
import epicarchitect.breakbadhabits.resources.event_duration_hours
import epicarchitect.breakbadhabits.resources.event_duration_minutes
import epicarchitect.breakbadhabits.resources.event_duration_title
import epicarchitect.breakbadhabits.resources.event_note_add
import epicarchitect.breakbadhabits.resources.event_note_placeholder
import epicarchitect.breakbadhabits.resources.event_record_delete_button
import epicarchitect.breakbadhabits.resources.event_record_editing_title_editing
import epicarchitect.breakbadhabits.resources.event_record_editing_title_new
import epicarchitect.breakbadhabits.resources.event_record_save_short
import epicarchitect.breakbadhabits.resources.time_range_error_future
import epicarchitect.breakbadhabits.screens.habits.details.previewHabitState
import epicarchitect.breakbadhabits.uikit.AsyncAction
import epicarchitect.breakbadhabits.uikit.CountInputChip
import epicarchitect.breakbadhabits.uikit.DateInputChip
import epicarchitect.breakbadhabits.uikit.Dialog
import epicarchitect.breakbadhabits.uikit.PreviewTheme
import epicarchitect.breakbadhabits.uikit.TimeInputChip
import epicarchitect.breakbadhabits.uikit.rememberAsyncAction
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant
import kotlin.uuid.Uuid

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HabitEventRecordSheet(
    habitId: Uuid,
    eventRecordId: Uuid?,
    onDismiss: () -> Unit
) {
    val state = rememberHabitEventRecordEditingState(
        eventRecordId = eventRecordId,
        habitId = habitId
    ) ?: return
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
    )
    val saveAction = rememberAsyncAction {
        if (saveHabitEventRecord(state)) {
            onDismiss()
        }
    }

    ModalBottomSheet(
        onDismissRequest = {
            if (!saveAction.isRunning) onDismiss()
        },
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        dragHandle = null
    ) {
        HabitEventRecordSheetContent(
            state = state,
            timeZone = AppTimeZone,
            saveAction = saveAction,
            onDismiss = onDismiss
        )
    }
}

@Composable
internal fun HabitEventRecordSheetContent(
    state: HabitEventRecordEditingScreenState,
    timeZone: TimeZone,
    saveAction: AsyncAction,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val habitRules = HabitsRules
    val title = stringResource(
        if (state.initialRecord == null) {
            Res.string.event_record_editing_title_new
        } else {
            Res.string.event_record_editing_title_editing
        }
    )
    val startLocal = state.timeRange.start.toLocalDateTime(timeZone)
    val today = Clock.System.now().toLocalDateTime(timeZone).date
    val duration = state.timeRange.endInclusive - state.timeRange.start
    val maxDurationMinutes = ((Clock.System.now() - state.timeRange.start)
        .inWholeMinutes.toInt()).coerceAtLeast(0)
    val availablePresets = listOf(10, 15, 30, 60, 120)
        .filter { it <= maxDurationMinutes }
    var showDurationMenu by rememberSaveable { mutableStateOf(false) }
    var showCustomDurationDialog by rememberSaveable { mutableStateOf(false) }
    var showDeletion by rememberSaveable { mutableStateOf(false) }
    var noteExpanded by rememberSaveable { mutableStateOf(state.comment.isNotBlank()) }
    var shouldFocusNote by remember { mutableStateOf(false) }
    val noteFocusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    val saveText = stringResource(Res.string.event_record_save_short)
    val startDateLabel = if (startLocal.date == today) {
        stringResource(Res.string.event_date_today)
    } else {
        startLocal.date.formatted()
    }
    val startTimeLabel = startLocal.time.formatted()
    val canAddDuration = isDurationAvailable(
        start = state.timeRange.start,
        now = Clock.System.now()
    )

    LaunchedEffect(shouldFocusNote, noteExpanded) {
        if (shouldFocusNote && noteExpanded) {
            noteFocusRequester.requestFocus()
            keyboardController?.show()
            shouldFocusNote = false
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .imePadding()
            .padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 24.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                modifier = Modifier.weight(1f),
                text = title,
                style = MaterialTheme.typography.titleLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                softWrap = false
            )
            Button(
                enabled = !saveAction.isRunning,
                onClick = { saveAction() },
                shape = CircleShape,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                modifier = Modifier.heightIn(min = 40.dp)
            ) {
                Text(
                    text = saveText,
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }

        CountInputChip(
            count = state.eventCount,
            onCountChange = {
                state.eventCount = it
            },
            label = { count ->
                pluralStringResource(
                    Res.plurals.event_count_unit,
                    count,
                    count
                )
            }
        )

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            DateInputChip(
                selectedDate = startLocal.date,
                label = { startDateLabel },
                icon = Icons.Filled.CalendarToday,
                maxDate = today,
                timeZone = timeZone,
                onValueChange = { newDate ->
                    val newStart = LocalDateTime(newDate, startLocal.time).toInstant(timeZone)
                    state.timeRange = newStart..(newStart + duration)
                    state.timeRangeError = null
                },
                onClearClick = {},
                showClear = false,
                modifier = Modifier
            )
            TimeInputChip(
                selectedTime = startLocal.time,
                label = { startTimeLabel },
                icon = Icons.Filled.Schedule,
                onValueChange = { newTime ->
                    val newStart = LocalDateTime(startLocal.date, newTime).toInstant(timeZone)
                    state.timeRange = newStart..(newStart + duration)
                    state.timeRangeError = null
                },
                onClearClick = {},
                showClear = false,
                modifier = Modifier
            )
        }
        state.timeRangeError?.let {
            FormError(stringResource(Res.string.time_range_error_future))
        }

        if (duration > Duration.ZERO || canAddDuration) {
            Box {
                if (duration > Duration.ZERO) {
                    InputChip(
                        selected = true,
                        onClick = { showDurationMenu = true },
                        leadingIcon = {
                            Icon(
                                modifier = Modifier.size(18.dp),
                                imageVector = Icons.Filled.Schedule,
                                contentDescription = null
                            )
                        },
                        label = { Text(duration.formattedFull()) },
                        trailingIcon = {
                            IconButton(
                                modifier = Modifier.size(18.dp),
                                onClick = {
                                    state.timeRange =
                                        state.timeRange.start..state.timeRange.start
                                    state.timeRangeError = null
                                    showDurationMenu = false
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Clear,
                                    contentDescription = null
                                )
                            }
                        }
                    )
                } else {
                    AssistChip(
                        onClick = { showDurationMenu = true },
                        leadingIcon = {
                            Icon(
                                modifier = Modifier.size(18.dp),
                                imageVector = Icons.Filled.Add,
                                contentDescription = null
                            )
                        },
                        label = { Text(stringResource(Res.string.event_duration_title)) }
                    )
                }
                DropdownMenu(
                    expanded = showDurationMenu,
                    onDismissRequest = { showDurationMenu = false }
                ) {
                    availablePresets.forEach { preset ->
                        DropdownMenuItem(
                            text = { Text(durationPresetLabel(preset)) },
                            onClick = {
                                state.timeRange = state.timeRange.start..
                                        (state.timeRange.start + preset.minutes)
                                state.timeRangeError = null
                                showDurationMenu = false
                            }
                        )
                    }
                    if (availablePresets.isNotEmpty()) {
                        HorizontalDivider()
                    }
                    DropdownMenuItem(
                        text = { Text(stringResource(Res.string.event_duration_custom)) },
                        onClick = {
                            showDurationMenu = false
                            showCustomDurationDialog = true
                        }
                    )
                }
            }
        }

        if (!noteExpanded) {
            AssistChip(
                onClick = {
                    noteExpanded = true
                    shouldFocusNote = true
                },
                leadingIcon = {
                    Icon(
                        modifier = Modifier.size(18.dp),
                        imageVector = Icons.Filled.Add,
                        contentDescription = null
                    )
                },
                label = { Text(stringResource(Res.string.event_note_add)) }
            )
        } else {
            OutlinedTextField(
                modifier = Modifier
                    .padding(top = 8.dp)
                    .fillMaxWidth()
                    .focusRequester(noteFocusRequester),
                value = state.comment,
                onValueChange = {
                    val limited = limitHabitEventComment(
                        comment = it,
                        maxLength = habitRules.maxEventCommentLength
                    )
                    state.comment = limited
                    state.commentError = checkHabitEventComment(
                        comment = limited,
                        maxLength = habitRules.maxEventCommentLength
                    )
                },
                placeholder = { Text(stringResource(Res.string.event_note_placeholder)) },
                trailingIcon = {
                    IconButton(
                        onClick = {
                            state.comment = ""
                            state.commentError = null
                            noteExpanded = false
                            shouldFocusNote = false
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Clear,
                            contentDescription = null
                        )
                    }
                },
                supportingText = {
                    Text(
                        text = state.commentError?.let { error ->
                            when (error) {
                                is HabitEventCommentError.TooLong -> stringResource(
                                    Res.string.comment_error_too_long,
                                    error.maxLength
                                )
                            }
                        } ?: "${state.comment.length} / ${habitRules.maxEventCommentLength}",
                        color = if (state.commentError != null) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                },
                isError = state.commentError != null,
                minLines = 3,
                maxLines = 6
            )
        }

        Spacer(Modifier.height(16.dp))

        if (state.initialRecord != null) {
            Spacer(Modifier.height(8.dp))
            TextButton(
                modifier = Modifier.fillMaxWidth(),
                onClick = { showDeletion = true }
            ) {
                Text(
                    text = stringResource(Res.string.event_record_delete_button),
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
    }

    if (showCustomDurationDialog) {
        HabitEventCustomDurationDialog(
            start = state.timeRange.start,
            currentDuration = duration,
            timeZone = timeZone,
            onDismiss = { showCustomDurationDialog = false },
            onConfirm = { range ->
                state.timeRange = range
                state.timeRangeError = null
                showCustomDurationDialog = false
            }
        )
    }

    if (showDeletion && state.initialRecord != null) {
        HabitEventRecordDeletionDialog(
            recordId = state.initialRecord.id,
            onDismiss = { showDeletion = false },
            onDeleted = onDismiss
        )
    }
}

@Composable
private fun FormError(text: String) {
    Text(
        modifier = Modifier.padding(top = 4.dp),
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.error
    )
}

@Composable
private fun durationPresetLabel(minutes: Int): String {
    return stringResource(
        when (minutes) {
            10 -> Res.string.event_duration_10_minutes
            15 -> Res.string.event_duration_15_minutes
            30 -> Res.string.event_duration_30_minutes
            60 -> Res.string.event_duration_1_hour
            120 -> Res.string.event_duration_2_hours
            else -> Res.string.event_duration_custom
        }
    )
}

@Composable
private fun HabitEventCustomDurationDialog(
    start: Instant,
    currentDuration: Duration,
    timeZone: TimeZone,
    onDismiss: () -> Unit,
    onConfirm: (ClosedRange<Instant>) -> Unit
) {
    val now = Clock.System.now()
    val maxDuration = (now - start).coerceAtLeast(Duration.ZERO)
    val showDays = maxDuration >= 1.days
    val showHours = maxDuration >= 1.hours
    val maxMinutes = maxDuration.inWholeMinutes.toInt()
    val initialMinutes = (currentDuration.inWholeMinutes.toInt().takeIf { it > 0 } ?: 30)
        .coerceAtMost(maxMinutes.coerceAtLeast(1))
    var daysText by rememberSaveable {
        mutableStateOf((initialMinutes / 1440).toString())
    }
    var hoursText by rememberSaveable {
        mutableStateOf(((initialMinutes % 1440) / 60).toString())
    }
    var minutesText by rememberSaveable {
        mutableStateOf((initialMinutes % 60).toString())
    }
    var errorText by rememberSaveable { mutableStateOf<String?>(null) }
    val zeroError = stringResource(Res.string.event_duration_error_zero)
    val futureError = stringResource(Res.string.event_duration_error_future)
    val durationMinutes =
        (daysText.toIntOrNull() ?: 0) * 1440 +
                (hoursText.toIntOrNull() ?: 0) * 60 +
                (minutesText.toIntOrNull() ?: 0)
    val durationPreview = durationRange(
        start = start,
        duration = durationMinutes.minutes
    )
    val previewStartLocal = start.toLocalDateTime(timeZone)
    val previewEndLocal = durationPreview.endInclusive.toLocalDateTime(timeZone)
    val previewStartText = if (previewStartLocal.date == previewEndLocal.date) {
        previewStartLocal.time.formatted()
    } else {
        previewStartLocal.formatted()
    }
    val previewEndText = if (previewStartLocal.date == previewEndLocal.date) {
        previewEndLocal.time.formatted()
    } else {
        previewEndLocal.formatted()
    }

    Dialog(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .widthIn(max = 360.dp)
                .verticalScroll(rememberScrollState())
                .padding(20.dp)
        ) {
            Text(
                text = stringResource(Res.string.event_duration_title),
                style = MaterialTheme.typography.titleLarge
            )

            Spacer(Modifier.height(12.dp))

            if (showDays) {
                OutlinedTextField(
                    modifier = Modifier.fillMaxWidth(),
                    value = daysText,
                    onValueChange = {
                        daysText = it.filter(Char::isDigit).take(3)
                        errorText = null
                    },
                    label = { Text(stringResource(Res.string.event_duration_days)) },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number
                    ),
                    singleLine = true
                )

                Spacer(Modifier.height(8.dp))
            }

            if (showHours) {
                OutlinedTextField(
                    modifier = Modifier.fillMaxWidth(),
                    value = hoursText,
                    onValueChange = {
                        val digits = it.filter(Char::isDigit).take(2)
                        hoursText = if ((digits.toIntOrNull() ?: 0) > 23) "23" else digits
                        errorText = null
                    },
                    label = { Text(stringResource(Res.string.event_duration_hours)) },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number
                    ),
                    singleLine = true
                )

                Spacer(Modifier.height(8.dp))
            }

            OutlinedTextField(
                modifier = Modifier.fillMaxWidth(),
                value = minutesText,
                onValueChange = {
                    val digits = it.filter(Char::isDigit).take(2)
                    minutesText = if ((digits.toIntOrNull() ?: 0) > 59) "59" else digits
                    errorText = null
                },
                label = { Text(stringResource(Res.string.event_duration_minutes)) },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number
                ),
                singleLine = true
            )

            Spacer(Modifier.height(12.dp))

            Text(
                text = "$previewStartText → $previewEndText · ${durationMinutes.minutes.formattedFull()}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            errorText?.let {
                FormError(it)
            }

            Spacer(Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onDismiss) {
                    Text(stringResource(Res.string.cancel))
                }
                Button(
                    onClick = {
                        when (
                            val validation = validateCustomDuration(
                                start = start,
                                durationMinutes = durationMinutes,
                                now = now
                            )
                        ) {
                            CustomDurationValidation.Zero -> errorText = zeroError
                            CustomDurationValidation.Future -> errorText = futureError
                            is CustomDurationValidation.Valid -> onConfirm(validation.range)
                        }
                    }
                ) {
                    Text(stringResource(Res.string.event_duration_done))
                }
            }
        }
    }
}

@Preview(widthDp = 360, heightDp = 640, name = "HabitEventRecordSheet")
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
                    iconId = 0
                ),
                defaultTimeRange = now..now
            )
        }
        HabitEventRecordSheetContent(
            state = state,
            timeZone = TimeZone.UTC,
            saveAction = PreviewIdleAsyncAction,
            onDismiss = {}
        )
    }
}

@Preview(widthDp = 360, heightDp = 900, name = "HabitEventRecordSheet editing")
@Composable
private fun HabitEventRecordSheetEditingPreview() {
    PreviewTheme {
        val preview = previewHabitState()
        val record = preview.habitEventRecords.first()
        val state = remember {
            HabitEventRecordEditingScreenState(
                initialRecord = record,
                habit = preview.habit,
                defaultTimeRange = record.startTime..record.endTime
            ).apply {
                eventCount = 4
            }
        }
        HabitEventRecordSheetContent(
            state = state,
            timeZone = TimeZone.UTC,
            saveAction = PreviewIdleAsyncAction,
            onDismiss = {}
        )
    }
}

@Preview(widthDp = 360, heightDp = 640, name = "HabitEventRecordSheet saving")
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
                    iconId = 0
                ),
                defaultTimeRange = now..now
            )
        }
        HabitEventRecordSheetContent(
            state = state,
            timeZone = TimeZone.UTC,
            saveAction = PreviewRunningAsyncAction,
            onDismiss = {}
        )
    }
}

@Preview(widthDp = 360, heightDp = 640, name = "HabitEventCustomDurationDialog")
@Composable
private fun HabitEventCustomDurationDialogPreview() {
    PreviewTheme {
        val start = Clock.System.now()
        HabitEventCustomDurationDialog(
            start = start,
            currentDuration = 30.minutes,
            timeZone = TimeZone.UTC,
            onDismiss = {},
            onConfirm = {}
        )
    }
}

@Preview(widthDp = 360, heightDp = 640, name = "HabitEventCustomDurationDialog days")
@Composable
private fun HabitEventCustomDurationDialogDaysPreview() {
    PreviewTheme {
        val start = Clock.System.now() - 2.days
        HabitEventCustomDurationDialog(
            start = start,
            currentDuration = 1.days + 2.hours,
            timeZone = TimeZone.UTC,
            onDismiss = {},
            onConfirm = {}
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
    now: Instant
): CustomDurationValidation {
    val range = durationRange(start, durationMinutes.minutes)
    return when {
        durationMinutes <= 0 -> CustomDurationValidation.Zero
        range.endInclusive > now -> CustomDurationValidation.Future
        else -> CustomDurationValidation.Valid(range)
    }
}

internal fun durationRange(
    start: Instant,
    duration: Duration
): ClosedRange<Instant> {
    return start..(start + duration)
}

internal fun isDurationAvailable(
    start: Instant,
    now: Instant
): Boolean {
    return start <= now - 10.minutes
}

private object PreviewIdleAsyncAction : AsyncAction {
    override val isRunning = false
    override fun invoke() = Unit
}

private object PreviewRunningAsyncAction : AsyncAction {
    override val isRunning = true
    override fun invoke() = Unit
}
