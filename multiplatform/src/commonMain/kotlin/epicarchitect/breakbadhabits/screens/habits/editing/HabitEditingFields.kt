package epicarchitect.breakbadhabits.screens.habits.editing

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import epicarchitect.breakbadhabits.format.formatted
import epicarchitect.breakbadhabits.habits.HabitIcon
import epicarchitect.breakbadhabits.habits.HabitIcons
import epicarchitect.breakbadhabits.habits.HabitNewNameError
import epicarchitect.breakbadhabits.resources.Res
import epicarchitect.breakbadhabits.resources.habit_editing_last_event_add_time
import epicarchitect.breakbadhabits.resources.habit_editing_last_event_date
import epicarchitect.breakbadhabits.resources.habit_editing_last_event_title
import epicarchitect.breakbadhabits.resources.habit_editing_name_required
import epicarchitect.breakbadhabits.resources.habit_editing_templates
import epicarchitect.breakbadhabits.resources.habit_icon_title
import epicarchitect.breakbadhabits.resources.habit_name_error_already_used
import epicarchitect.breakbadhabits.resources.habit_name_error_empty
import epicarchitect.breakbadhabits.resources.habit_name_error_too_long
import epicarchitect.breakbadhabits.resources.habit_name_title
import epicarchitect.breakbadhabits.resources.time_range_error_future
import epicarchitect.breakbadhabits.uikit.DateInputChip
import epicarchitect.breakbadhabits.uikit.TimeInputChip
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Clock

@Composable
internal fun HabitFields(
    state: HabitEditingScreenState,
    isNew: Boolean,
    nameTemplateApplyRequest: Int,
    onIconClick: () -> Unit,
    onTemplatesClick: () -> Unit,
) {
    val fontScale = LocalDensity.current.fontScale
    val iconFieldWidth = if (fontScale >= 1.5f) 88.dp else 68.dp
    val fieldHeight = if (fontScale >= 1.5f) 72.dp else 56.dp
    val selectedIcon = HabitIcons.getById(state.selectedIconId)

    Column(modifier = Modifier.fillMaxWidth()) {
        HabitFieldsHeader(
            isNew = isNew,
            iconFieldWidth = iconFieldWidth,
            onTemplatesClick = onTemplatesClick,
        )
        Spacer(Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top,
        ) {
            HabitIconField(
                selectedIcon = selectedIcon,
                iconWidth = iconFieldWidth,
                iconHeight = fieldHeight,
                onClick = onIconClick,
            )
            HabitNameField(
                state = state,
                fieldHeight = fieldHeight,
                nameTemplateApplyRequest = nameTemplateApplyRequest,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun HabitFieldsHeader(
    isNew: Boolean,
    iconFieldWidth: Dp,
    onTemplatesClick: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Bottom,
    ) {
        Text(
            modifier = Modifier.width(iconFieldWidth),
            text = stringResource(Res.string.habit_icon_title),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.width(10.dp))
        Text(
            modifier = Modifier.weight(1f),
            text = stringResource(Res.string.habit_name_title),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        if (isNew) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onTemplatesClick)
                    .padding(start = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(Res.string.habit_editing_templates),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.width(2.dp))
                Icon(
                    modifier = Modifier.size(14.dp),
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Composable
private fun HabitIconField(
    selectedIcon: HabitIcon,
    iconWidth: Dp,
    iconHeight: Dp,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .width(iconWidth)
            .height(iconHeight),
        onClick = onClick,
        shape = MaterialTheme.shapes.extraSmall,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant,
        ),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                modifier = Modifier.size(24.dp),
                imageVector = selectedIcon.imageVector,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun HabitNameField(
    state: HabitEditingScreenState,
    fieldHeight: Dp,
    nameTemplateApplyRequest: Int,
    modifier: Modifier = Modifier,
) {
    var nameFieldValue by remember {
        mutableStateOf(TextFieldValue(text = state.habitName, selection = TextRange(state.habitName.length)))
    }
    val focusManager = LocalFocusManager.current
    LaunchedEffect(nameTemplateApplyRequest) {
        if (nameTemplateApplyRequest > 0) {
            nameFieldValue = TextFieldValue(text = state.habitName, selection = TextRange(state.habitName.length))
        }
    }
    Column(modifier = modifier) {
        OutlinedTextField(
            modifier = Modifier
                .fillMaxWidth()
                .height(fieldHeight),
            value = nameFieldValue,
            onValueChange = {
                nameFieldValue = it
                state.habitName = it.text
                state.habitNameError = null
            },
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
                imeAction = ImeAction.Done,
            ),
            keyboardActions = KeyboardActions(
                onDone = { focusManager.clearFocus() },
            ),
            placeholder = {
                Text(text = stringResource(Res.string.habit_editing_name_required))
            },
            singleLine = true,
            isError = state.habitNameError != null,
            shape = MaterialTheme.shapes.extraSmall,
            textStyle = MaterialTheme.typography.bodyLarge,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                cursorColor = MaterialTheme.colorScheme.primary,
            ),
        )
        state.habitNameError?.let { error ->
            HabitNameErrorText(error = error)
        }
    }
}

@Composable
private fun HabitNameErrorText(error: HabitNewNameError) {
    Text(
        modifier = Modifier.padding(top = 4.dp),
        text = when (error) {
            HabitNewNameError.AlreadyUsed -> stringResource(
                Res.string.habit_name_error_already_used,
            )

            HabitNewNameError.Empty -> stringResource(
                Res.string.habit_name_error_empty,
            )

            is HabitNewNameError.TooLong -> stringResource(
                Res.string.habit_name_error_too_long,
                error.maxLength,
            )
        },
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.error,
    )
}

@Composable
internal fun LastEventSection(
    state: HabitEditingScreenState,
    dateTimeZone: TimeZone,
) {
    Column(modifier = Modifier.padding(top = 18.dp)) {
        Text(
            text = stringResource(Res.string.habit_editing_last_event_title),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(4.dp))

        LastEventInputs(
            state = state,
            dateTimeZone = dateTimeZone,
        )

        state.lastEventError?.let {
            Text(
                modifier = Modifier.padding(top = 6.dp),
                text = stringResource(Res.string.time_range_error_future),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }
    }
}

@Composable
private fun LastEventInputs(
    state: HabitEditingScreenState,
    dateTimeZone: TimeZone,
) {
    val date = state.lastEventDate
    val today = Clock.System.now().toLocalDateTime(dateTimeZone).date
    val dateText = date?.formatted() ?: stringResource(Res.string.habit_editing_last_event_date)
    val timeText = state.lastEventTime?.formatted()
        ?: stringResource(Res.string.habit_editing_last_event_add_time)

    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        DateInputChip(
            selectedDate = date,
            label = { dateText },
            icon = Icons.Filled.CalendarToday,
            maxDate = today,
            timeZone = dateTimeZone,
            onValueChange = {
                state.lastEventDate = it
                state.lastEventError = null
            },
            onClearClick = {
                state.lastEventDate = null
                state.lastEventTime = null
                state.lastEventError = null
            },
            modifier = Modifier,
        )
        if (date != null) {
            TimeInputChip(
                selectedTime = state.lastEventTime,
                label = { timeText },
                icon = Icons.Filled.Schedule,
                onValueChange = {
                    state.lastEventTime = it
                    state.lastEventError = null
                },
                onClearClick = {
                    state.lastEventTime = null
                    state.lastEventError = null
                },
                modifier = Modifier,
            )
        }
    }
}
