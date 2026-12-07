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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import epicarchitect.breakbadhabits.format.formatted
import epicarchitect.breakbadhabits.format.formattedFull
import epicarchitect.breakbadhabits.habits.HabitEventCommentError
import epicarchitect.breakbadhabits.habits.checkHabitEventComment
import epicarchitect.breakbadhabits.habits.limitHabitEventComment
import epicarchitect.breakbadhabits.resources.Res
import epicarchitect.breakbadhabits.resources.comment_error_too_long
import epicarchitect.breakbadhabits.resources.event_count_unit
import epicarchitect.breakbadhabits.resources.event_date_today
import epicarchitect.breakbadhabits.resources.event_duration_10_minutes
import epicarchitect.breakbadhabits.resources.event_duration_15_minutes
import epicarchitect.breakbadhabits.resources.event_duration_1_hour
import epicarchitect.breakbadhabits.resources.event_duration_2_hours
import epicarchitect.breakbadhabits.resources.event_duration_30_minutes
import epicarchitect.breakbadhabits.resources.event_duration_custom
import epicarchitect.breakbadhabits.resources.event_duration_title
import epicarchitect.breakbadhabits.resources.event_note_add
import epicarchitect.breakbadhabits.resources.event_note_placeholder
import epicarchitect.breakbadhabits.resources.event_record_delete_button
import epicarchitect.breakbadhabits.resources.time_range_error_future
import epicarchitect.breakbadhabits.uikit.CountInputChip
import epicarchitect.breakbadhabits.uikit.DateInputChip
import epicarchitect.breakbadhabits.uikit.TimeInputChip
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.uuid.Uuid

@Composable
internal fun HabitEventRecordHeader(
    title: String,
    saveText: String,
    saveEnabled: Boolean,
    onSave: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            modifier = Modifier.weight(1f),
            text = title,
            style = MaterialTheme.typography.titleLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            softWrap = false,
        )
        Button(
            enabled = saveEnabled,
            onClick = onSave,
            shape = CircleShape,
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            modifier = Modifier.heightIn(min = 40.dp),
        ) {
            Text(
                text = saveText,
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}

@Composable
internal fun HabitEventRecordCountInput(state: HabitEventRecordEditingScreenState) {
    CountInputChip(
        count = state.eventCount,
        onCountChange = { state.eventCount = it },
        label = { count ->
            pluralStringResource(Res.plurals.event_count_unit, count, count)
        },
    )
}

@Composable
internal fun HabitEventRecordDateTimeSection(
    state: HabitEventRecordEditingScreenState,
    timeZone: TimeZone,
    startLocal: LocalDateTime,
    today: LocalDate,
) {
    val startDateLabel = if (startLocal.date == today) {
        stringResource(Res.string.event_date_today)
    } else {
        startLocal.date.formatted()
    }
    val startTimeLabel = startLocal.time.formatted()
    val duration = state.timeRange.endInclusive - state.timeRange.start

    Column {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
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
                onClearClick = null,
                modifier = Modifier,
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
                onClearClick = null,
                modifier = Modifier,
            )
        }
        state.timeRangeError?.let {
            FormError(stringResource(Res.string.time_range_error_future))
        }
    }
}

@Composable
internal fun HabitEventDurationSection(
    state: HabitEventRecordEditingScreenState,
    onCustomDurationClick: () -> Unit,
) {
    val now = Clock.System.now()
    val duration = state.timeRange.endInclusive - state.timeRange.start
    val maxDurationMinutes = (now - state.timeRange.start).inWholeMinutes.toInt().coerceAtLeast(0)
    var showMenu by rememberSaveable { mutableStateOf(false) }

    if (duration > Duration.ZERO || isDurationAvailable(state.timeRange.start, now)) {
        Box {
            HabitEventDurationChip(
                duration = duration,
                onMenuClick = { showMenu = true },
                onClear = {
                    state.timeRange = state.timeRange.start..state.timeRange.start
                    state.timeRangeError = null
                    showMenu = false
                },
            )
            HabitEventDurationMenu(
                expanded = showMenu,
                maxDurationMinutes = maxDurationMinutes,
                onDismiss = { showMenu = false },
                onPresetClick = { preset ->
                    state.timeRange =
                        state.timeRange.start..(state.timeRange.start + preset.minutes)
                    state.timeRangeError = null
                    showMenu = false
                },
                onCustomClick = {
                    showMenu = false
                    onCustomDurationClick()
                },
            )
        }
    }
}

@Composable
private fun HabitEventDurationChip(
    duration: Duration,
    onMenuClick: () -> Unit,
    onClear: () -> Unit,
) {
    if (duration > Duration.ZERO) {
        InputChip(
            selected = true,
            onClick = onMenuClick,
            leadingIcon = {
                Icon(
                    modifier = Modifier.size(18.dp),
                    imageVector = Icons.Filled.Schedule,
                    contentDescription = null,
                )
            },
            label = { Text(duration.formattedFull()) },
            trailingIcon = {
                IconButton(
                    modifier = Modifier.size(18.dp),
                    onClick = onClear,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Clear,
                        contentDescription = null,
                    )
                }
            },
        )
    } else {
        AssistChip(
            onClick = onMenuClick,
            leadingIcon = {
                Icon(
                    modifier = Modifier.size(18.dp),
                    imageVector = Icons.Filled.Add,
                    contentDescription = null,
                )
            },
            label = { Text(stringResource(Res.string.event_duration_title)) },
        )
    }
}

@Composable
private fun HabitEventDurationMenu(
    expanded: Boolean,
    maxDurationMinutes: Int,
    onDismiss: () -> Unit,
    onPresetClick: (Int) -> Unit,
    onCustomClick: () -> Unit,
) {
    val presets = listOf(10, 15, 30, 60, 120)
        .filter { it <= maxDurationMinutes }
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
    ) {
        presets.forEach { preset ->
            DropdownMenuItem(
                text = { Text(stringResource(durationPresetResource(preset))) },
                onClick = { onPresetClick(preset) },
            )
        }
        if (presets.isNotEmpty()) {
            HorizontalDivider()
        }
        DropdownMenuItem(
            text = { Text(stringResource(Res.string.event_duration_custom)) },
            onClick = onCustomClick,
        )
    }
}

private const val PRESET_TEN_MINUTES = 10
private const val PRESET_FIFTEEN_MINUTES = 15
private const val PRESET_THIRTY_MINUTES = 30
private const val PRESET_SIXTY_MINUTES = 60
private const val PRESET_ONE_HUNDRED_TWENTY_MINUTES = 120

private fun durationPresetResource(minutes: Int) = when (minutes) {
    PRESET_TEN_MINUTES -> Res.string.event_duration_10_minutes
    PRESET_FIFTEEN_MINUTES -> Res.string.event_duration_15_minutes
    PRESET_THIRTY_MINUTES -> Res.string.event_duration_30_minutes
    PRESET_SIXTY_MINUTES -> Res.string.event_duration_1_hour
    PRESET_ONE_HUNDRED_TWENTY_MINUTES -> Res.string.event_duration_2_hours
    else -> Res.string.event_duration_custom
}

@Composable
internal fun HabitEventNoteSection(
    state: HabitEventRecordEditingScreenState,
    maxCommentLength: Int,
) {
    var noteExpanded by rememberSaveable { mutableStateOf(state.comment.isNotBlank()) }
    var shouldFocusNote by remember { mutableStateOf(false) }
    val noteFocusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current

    LaunchedEffect(shouldFocusNote, noteExpanded) {
        if (shouldFocusNote && noteExpanded) {
            noteFocusRequester.requestFocus()
            keyboardController?.show()
            shouldFocusNote = false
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
                    contentDescription = null,
                )
            },
            label = { Text(stringResource(Res.string.event_note_add)) },
        )
    } else {
        HabitEventNoteField(
            state = state,
            maxCommentLength = maxCommentLength,
            focusRequester = noteFocusRequester,
            onClear = {
                state.comment = ""
                state.commentError = null
                noteExpanded = false
                shouldFocusNote = false
            },
        )
    }
}

@Composable
private fun HabitEventNoteField(
    state: HabitEventRecordEditingScreenState,
    maxCommentLength: Int,
    focusRequester: FocusRequester,
    onClear: () -> Unit,
) {
    OutlinedTextField(
        modifier = Modifier
            .padding(top = 8.dp)
            .fillMaxWidth()
            .focusRequester(focusRequester),
        value = state.comment,
        onValueChange = {
            val limited = limitHabitEventComment(
                comment = it,
                maxLength = maxCommentLength,
            )
            state.comment = limited
            state.commentError = checkHabitEventComment(
                comment = limited,
                maxLength = maxCommentLength,
            )
        },
        placeholder = { Text(stringResource(Res.string.event_note_placeholder)) },
        trailingIcon = {
            IconButton(onClick = onClear) {
                Icon(
                    imageVector = Icons.Filled.Clear,
                    contentDescription = null,
                )
            }
        },
        supportingText = {
            HabitEventCommentSupportingText(
                comment = state.comment,
                commentError = state.commentError,
                maxCommentLength = maxCommentLength,
            )
        },
        isError = state.commentError != null,
        minLines = 3,
        maxLines = 6,
    )
}

@Composable
private fun HabitEventCommentSupportingText(
    comment: String,
    commentError: HabitEventCommentError?,
    maxCommentLength: Int,
) {
    Text(
        text = commentError?.let { error ->
            when (error) {
                is HabitEventCommentError.TooLong -> stringResource(
                    Res.string.comment_error_too_long,
                    error.maxLength,
                )
            }
        } ?: "${comment.length} / $maxCommentLength",
        color = if (commentError != null) {
            MaterialTheme.colorScheme.error
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
    )
}

@Composable
internal fun HabitEventRecordDeleteSection(
    recordId: Uuid?,
    onDelete: () -> Unit,
) {
    var showDeletion by rememberSaveable { mutableStateOf(false) }

    Column {
        if (recordId != null) {
            Spacer(Modifier.height(8.dp))
            TextButton(
                modifier = Modifier.fillMaxWidth(),
                onClick = { showDeletion = true },
            ) {
                Text(
                    text = stringResource(Res.string.event_record_delete_button),
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
        if (showDeletion && recordId != null) {
            HabitEventRecordDeletionDialog(
                recordId = recordId,
                onDismiss = { showDeletion = false },
                onDelete = onDelete,
            )
        }
    }
}
