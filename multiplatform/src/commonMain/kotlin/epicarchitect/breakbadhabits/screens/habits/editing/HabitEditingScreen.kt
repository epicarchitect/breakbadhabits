package epicarchitect.breakbadhabits.screens.habits.editing

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import epicarchitect.breakbadhabits.database.Habit
import epicarchitect.breakbadhabits.format.formatted
import epicarchitect.breakbadhabits.habits.HabitIcon
import epicarchitect.breakbadhabits.habits.HabitIcons
import epicarchitect.breakbadhabits.habits.HabitNewNameError
import epicarchitect.breakbadhabits.habits.HabitsRules
import epicarchitect.breakbadhabits.habits.checkHabitEventRecordTimeRange
import epicarchitect.breakbadhabits.habits.checkHabitNewName
import epicarchitect.breakbadhabits.infrastructure.AppDatabase
import epicarchitect.breakbadhabits.infrastructure.AppTimeZone
import epicarchitect.breakbadhabits.resources.Res
import epicarchitect.breakbadhabits.resources.habit_editing_apply
import epicarchitect.breakbadhabits.resources.cancel
import epicarchitect.breakbadhabits.resources.habit_editing_last_event_add_time
import epicarchitect.breakbadhabits.resources.habit_editing_last_event_date
import epicarchitect.breakbadhabits.resources.habit_editing_last_event_title
import epicarchitect.breakbadhabits.resources.habit_editing_name_required
import epicarchitect.breakbadhabits.resources.habit_editing_save
import epicarchitect.breakbadhabits.resources.habit_editing_templates
import epicarchitect.breakbadhabits.resources.habit_editing_templates_title
import epicarchitect.breakbadhabits.resources.habit_editing_title_editing
import epicarchitect.breakbadhabits.resources.habit_editing_title_new
import epicarchitect.breakbadhabits.resources.habit_icon_title
import epicarchitect.breakbadhabits.resources.habit_name_error_already_used
import epicarchitect.breakbadhabits.resources.habit_name_error_empty
import epicarchitect.breakbadhabits.resources.habit_name_error_too_long
import epicarchitect.breakbadhabits.resources.habit_name_title
import epicarchitect.breakbadhabits.resources.habit_template_alcohol
import epicarchitect.breakbadhabits.resources.habit_template_coffee
import epicarchitect.breakbadhabits.resources.habit_template_energy_drinks
import epicarchitect.breakbadhabits.resources.habit_template_fastfood
import epicarchitect.breakbadhabits.resources.habit_template_games
import epicarchitect.breakbadhabits.resources.habit_template_night_eating
import epicarchitect.breakbadhabits.resources.habit_template_phone
import epicarchitect.breakbadhabits.resources.habit_template_scrolling
import epicarchitect.breakbadhabits.resources.habit_template_shopping
import epicarchitect.breakbadhabits.resources.habit_template_smoking
import epicarchitect.breakbadhabits.resources.habit_template_social
import epicarchitect.breakbadhabits.resources.habit_template_sweets
import epicarchitect.breakbadhabits.resources.time_range_error_future
import epicarchitect.breakbadhabits.screens.root.LocalNavBackStack
import epicarchitect.breakbadhabits.uikit.AdaptiveContent
import epicarchitect.breakbadhabits.uikit.AppBackButton
import epicarchitect.breakbadhabits.uikit.AppTopBar
import epicarchitect.breakbadhabits.uikit.AsyncAction
import epicarchitect.breakbadhabits.uikit.AsyncPrimaryButton
import epicarchitect.breakbadhabits.uikit.DateInputChip
import epicarchitect.breakbadhabits.uikit.Dialog
import epicarchitect.breakbadhabits.uikit.PreviewTheme
import epicarchitect.breakbadhabits.uikit.SingleSelectionGrid
import epicarchitect.breakbadhabits.uikit.TimeInputChip
import epicarchitect.breakbadhabits.uikit.rememberAsyncAction
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Clock
import kotlin.uuid.Uuid

private data class HabitTemplate(
    val iconId: Int,
    val title: String
)

@Composable
fun HabitEditingScreen(habitId: Uuid?) {
    val state = rememberHabitEditingScreenState(habitId) ?: return
    val navBackStack = LocalNavBackStack.current
    var showDeletion by remember { mutableStateOf(false) }
    val editingHabitId = state.initialHabit?.id
    val saveAction = rememberAsyncAction {
        state.habitNameError = checkHabitNewName(
            newName = state.habitName,
            initialName = state.initialHabit?.name,
            maxLength = HabitsRules.maxHabitNameLength,
            nameIsExists = { AppDatabase.habitsDao.countWithName(it) > 0L }
        )
        if (state.habitNameError != null) {
            return@rememberAsyncAction
        }

        val now = Clock.System.now()
        val eventTime = state.lastEventDate?.let { date ->
            val nowDateTime = now.toLocalDateTime(AppTimeZone)
            val time = state.lastEventTime ?: if (date == nowDateTime.date) {
                nowDateTime.time
            } else {
                LocalTime(23, 59)
            }
            LocalDateTime(date, time).toInstant(AppTimeZone)
        }
        state.lastEventError = eventTime?.let {
            checkHabitEventRecordTimeRange(it..it, now)
        }
        if (state.lastEventError != null) {
            return@rememberAsyncAction
        }

        val habitId = state.initialHabit?.id ?: Uuid.generateV7()
        if (state.initialHabit != null) {
            AppDatabase.habitsDao.update(
                id = habitId,
                name = state.habitName.trim(),
                iconId = state.selectedIconId
            )
        } else {
            AppDatabase.habitsDao.insert(
                id = habitId,
                name = state.habitName.trim(),
                iconId = state.selectedIconId
            )
            eventTime?.let { time ->
                AppDatabase.habitEventRecordsDao.insert(
                    id = Uuid.generateV7(),
                    habitId = habitId,
                    startTime = time,
                    endTime = time,
                    eventCount = 1,
                    comment = ""
                )
            }
        }

        navBackStack.removeLastOrNull()
    }
    if (showDeletion && editingHabitId != null) {
        HabitDeletionDialog(
            habitId = editingHabitId,
            onDismiss = { showDeletion = false },
            onDeleted = {
                while (navBackStack.size > 1) navBackStack.removeLastOrNull()
            }
        )
    }

    HabitEditingScreenContent(
        state = state,
        isNew = habitId == null,
        saveAction = saveAction,
        onBack = { navBackStack.removeLastOrNull() },
        onDelete = { showDeletion = true }
    )
}

@Composable
internal fun HabitEditingScreenContent(
    state: HabitEditingScreenState,
    isNew: Boolean,
    saveAction: AsyncAction,
    onBack: () -> Unit,
    onDelete: () -> Unit
) {
    var showIconPicker by remember { mutableStateOf(false) }
    var showTemplates by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current
    var nameTemplateApplyRequest by remember { mutableIntStateOf(0) }
    val templates = listOf(
        HabitTemplate(0, stringResource(Res.string.habit_template_smoking)),
        HabitTemplate(6, stringResource(Res.string.habit_template_alcohol)),
        HabitTemplate(8, stringResource(Res.string.habit_template_coffee)),
        HabitTemplate(12, stringResource(Res.string.habit_template_sweets)),
        HabitTemplate(26, stringResource(Res.string.habit_template_fastfood)),
        HabitTemplate(1, stringResource(Res.string.habit_template_phone)),
        HabitTemplate(9, stringResource(Res.string.habit_template_social)),
        HabitTemplate(20, stringResource(Res.string.habit_template_games)),
        HabitTemplate(25, stringResource(Res.string.habit_template_scrolling)),
        HabitTemplate(3, stringResource(Res.string.habit_template_shopping)),
        HabitTemplate(5, stringResource(Res.string.habit_template_night_eating)),
        HabitTemplate(23, stringResource(Res.string.habit_template_energy_drinks))
    )
    val selectedIcon = HabitIcons.getById(state.selectedIconId)
    val canSave = isNew.not() || state.habitName.isNotBlank()

    if (showIconPicker) {
        HabitIconPickerDialog(
            selectedIconId = state.selectedIconId,
            onDismiss = { showIconPicker = false },
            onSelected = {
                state.selectedIconId = it.id
                showIconPicker = false
            }
        )
    }

    if (showTemplates) {
        HabitTemplatesDialog(
            templates = templates,
            onDismiss = { showTemplates = false },
            onApply = { template ->
                state.habitName = template.title
                state.habitNameError = null
                state.selectedIconId = template.iconId
                showTemplates = false
                nameTemplateApplyRequest += 1
                focusManager.clearFocus()
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .imePadding()
    ) {
        AppTopBar(
            title = stringResource(
                if (isNew) Res.string.habit_editing_title_new
                else Res.string.habit_editing_title_editing
            ),
            navigationIcon = {
                AppBackButton(onClick = onBack)
            },
            actions = {
                if (isNew.not()) {
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Filled.Delete,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        )

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            AdaptiveContent(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(
                        start = 16.dp,
                        end = 16.dp,
                        top = 4.dp
                    )
                ) {
                    HabitFields(
                        state = state,
                        isNew = isNew,
                        selectedIcon = selectedIcon,
                        onIconClick = { showIconPicker = true },
                        onTemplatesClick = { showTemplates = true },
                        nameTemplateApplyRequest = nameTemplateApplyRequest
                    )

                    if (isNew) {
                        LastEventSection(
                            state = state,
                            dateTimeZone = AppTimeZone
                        )
                    }
                }
            }
        }

        AdaptiveContent(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                if (isNew && state.habitName.isBlank()) {
                    Text(
                        modifier = Modifier.fillMaxWidth(),
                        text = stringResource(Res.string.habit_editing_name_required),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                    Spacer(Modifier.height(6.dp))
                }
                AsyncPrimaryButton(
                    modifier = Modifier.fillMaxWidth(),
                    action = saveAction,
                    text = stringResource(Res.string.habit_editing_save),
                    enabled = canSave
                )
            }
        }
    }
}

@Composable
private fun HabitFields(
    state: HabitEditingScreenState,
    isNew: Boolean,
    selectedIcon: HabitIcon,
    onIconClick: () -> Unit,
    onTemplatesClick: () -> Unit,
    nameTemplateApplyRequest: Int
) {
    val fontScale = LocalDensity.current.fontScale
    val focusManager = LocalFocusManager.current
    val iconFieldWidth = if (fontScale >= 1.5f) 88.dp else 68.dp
    val fieldHeight = if (fontScale >= 1.5f) 72.dp else 56.dp
    var nameFieldValue by remember {
        mutableStateOf(
            TextFieldValue(
                text = state.habitName,
                selection = TextRange(state.habitName.length)
            )
        )
    }
    LaunchedEffect(nameTemplateApplyRequest) {
        if (nameTemplateApplyRequest > 0) {
            val end = state.habitName.length
            nameFieldValue = TextFieldValue(
                text = state.habitName,
                selection = TextRange(end)
            )
        }
    }
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom,
        ) {
            Text(
                modifier = Modifier.width(iconFieldWidth),
                text = stringResource(Res.string.habit_icon_title),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.width(10.dp))
            Text(
                modifier = Modifier.weight(1f),
                text = stringResource(Res.string.habit_name_title),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
            )
            if (isNew) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onTemplatesClick)
                        .padding(start = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(Res.string.habit_editing_templates),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.width(2.dp))
                    Icon(
                        modifier = Modifier.size(14.dp),
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top
        ) {
            Surface(
                modifier = Modifier
                    .width(iconFieldWidth)
                    .height(fieldHeight),
                onClick = onIconClick,
                shape = MaterialTheme.shapes.extraSmall,
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = androidx.compose.foundation.BorderStroke(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant
                )
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        modifier = Modifier.size(24.dp),
                        imageVector = selectedIcon.imageVector,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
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
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = { focusManager.clearFocus() }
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
                        cursorColor = MaterialTheme.colorScheme.primary
                    )
                )
                state.habitNameError?.let { error ->
                    Text(
                        modifier = Modifier.padding(top = 4.dp),
                        text = when (error) {
                            HabitNewNameError.AlreadyUsed -> stringResource(
                                Res.string.habit_name_error_already_used
                            )

                            HabitNewNameError.Empty -> stringResource(
                                Res.string.habit_name_error_empty
                            )

                            is HabitNewNameError.TooLong -> stringResource(
                                Res.string.habit_name_error_too_long,
                                error.maxLength
                            )
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

@Composable
private fun LastEventSection(
    state: HabitEditingScreenState,
    dateTimeZone: TimeZone
) {
    val date = state.lastEventDate
    val today = Clock.System.now().toLocalDateTime(dateTimeZone).date
    val dateText = date?.formatted() ?: stringResource(Res.string.habit_editing_last_event_date)
    val timeText = state.lastEventTime?.formatted()
        ?: stringResource(Res.string.habit_editing_last_event_add_time)

    Column(modifier = Modifier.padding(top = 18.dp)) {
        Text(
            text = stringResource(Res.string.habit_editing_last_event_title),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(4.dp))

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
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
                showClear = true,
                modifier = Modifier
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
                    showClear = true,
                    modifier = Modifier
                )
            }
        }

        state.lastEventError?.let {
            Text(
                modifier = Modifier.padding(top = 6.dp),
                text = stringResource(Res.string.time_range_error_future),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
        }
    }
}

@Composable
private fun HabitIconPickerDialog(
    selectedIconId: Int,
    onDismiss: () -> Unit,
    onSelected: (HabitIcon) -> Unit
) {
    var pendingIconId by remember { mutableStateOf(selectedIconId) }
    Dialog(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .widthIn(max = 360.dp)
                .heightIn(max = 560.dp)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            Text(
                text = stringResource(Res.string.habit_icon_title),
                style = MaterialTheme.typography.titleLarge
            )
            Spacer(Modifier.height(12.dp))
            SingleSelectionGrid(
                modifier = Modifier.fillMaxWidth(),
                items = HabitIcons.items,
                selectedItem = HabitIcons.getById(pendingIconId),
                onSelect = { pendingIconId = it.id },
                maxItemsInRow = 6,
                cell = { icon ->
                    Icon(
                        modifier = Modifier.size(24.dp),
                        imageVector = icon.imageVector,
                        contentDescription = null
                    )
                }
            )
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(
                    onClick = onDismiss,
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                ) {
                    Text(text = stringResource(Res.string.cancel))
                }
                TextButton(
                    onClick = { onSelected(HabitIcons.getById(pendingIconId)) }
                ) {
                    Text(text = stringResource(Res.string.habit_editing_apply))
                }
            }
        }
    }
}

@Composable
private fun HabitTemplatesDialog(
    templates: List<HabitTemplate>,
    onDismiss: () -> Unit,
    onApply: (HabitTemplate) -> Unit
) {
    var selectedTemplate by remember { mutableStateOf<HabitTemplate?>(null) }
    Dialog(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .widthIn(max = 360.dp)
                .heightIn(max = 560.dp)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            Text(
                text = stringResource(Res.string.habit_editing_templates_title),
                style = MaterialTheme.typography.titleLarge
            )
            Spacer(Modifier.height(12.dp))
            templates.chunked(2).forEach { rowTemplates ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    rowTemplates.forEach { template ->
                        TemplateCard(
                            modifier = Modifier.weight(1f),
                            template = template,
                            selected = selectedTemplate == template,
                            onClick = { selectedTemplate = template }
                        )
                    }
                    if (rowTemplates.size == 1) {
                        Spacer(Modifier.weight(1f))
                    }
                }
                Spacer(Modifier.height(7.dp))
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(
                    onClick = onDismiss,
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                ) {
                    Text(text = stringResource(Res.string.cancel))
                }
                TextButton(
                    enabled = selectedTemplate != null,
                    onClick = { selectedTemplate?.let(onApply) }
                ) {
                    Text(text = stringResource(Res.string.habit_editing_apply))
                }
            }
        }
    }
}

@Composable
private fun TemplateCard(
    modifier: Modifier,
    template: HabitTemplate,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier.height(46.dp),
        onClick = onClick,
        shape = MaterialTheme.shapes.small,
        color = if (selected) {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLowest
        },
        border = androidx.compose.foundation.BorderStroke(
            width = 1.dp,
            color = if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                modifier = Modifier.size(16.dp),
                imageVector = HabitIcons.getById(template.iconId).imageVector,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = template.title,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
            )
        }
    }
}

@Preview(widthDp = 360, heightDp = 800, name = "HabitEditingScreen create")
@Composable
private fun HabitEditingScreenCreatePreview() {
    PreviewTheme {
        val state = remember {
            HabitEditingScreenState(initialHabit = null)
        }
        HabitEditingScreenContent(
            state = state,
            isNew = true,
            saveAction = PreviewIdleHabitEditingSaveAction,
            onBack = {},
            onDelete = {}
        )
    }
}

@Preview(widthDp = 360, heightDp = 800, name = "HabitEditingScreen create with event")
@Composable
private fun HabitEditingScreenCreateEventPreview() {
    PreviewTheme {
        val state = remember {
            HabitEditingScreenState(initialHabit = null).apply {
                habitName = "Smoking"
                lastEventDate = LocalDate(2026, 11, 28)
                lastEventTime = LocalTime(16, 16)
            }
        }
        HabitEditingScreenContent(
            state = state,
            isNew = true,
            saveAction = PreviewIdleHabitEditingSaveAction,
            onBack = {},
            onDelete = {}
        )
    }
}

@Preview(widthDp = 360, heightDp = 800, name = "HabitEditingScreen edit")
@Composable
private fun HabitEditingScreenEditPreview() {
    PreviewTheme {
        val state = remember {
            HabitEditingScreenState(
                initialHabit = Habit(
                    id = Uuid.random(),
                    name = "Smoking",
                    iconId = 0
                )
            )
        }
        HabitEditingScreenContent(
            state = state,
            isNew = false,
            saveAction = PreviewIdleHabitEditingSaveAction,
            onBack = {},
            onDelete = {}
        )
    }
}

@Preview(widthDp = 360, heightDp = 750, name = "HabitTemplatesDialog")
@Composable
private fun HabitTemplatesDialogPreview() {
    PreviewTheme {
        HabitTemplatesDialog(
            templates = listOf(
                HabitTemplate(0, "Smoking"),
                HabitTemplate(23, "Energy drinks"),
                HabitTemplate(25, "Scrolling"),
                HabitTemplate(12, "Sweets")
            ),
            onDismiss = {},
            onApply = {}
        )
    }
}

@Preview(widthDp = 360, heightDp = 750, name = "HabitIconPickerDialog")
@Composable
private fun HabitIconPickerDialogPreview() {
    PreviewTheme {
        HabitIconPickerDialog(
            selectedIconId = 0,
            onDismiss = {},
            onSelected = {}
        )
    }
}

private object PreviewIdleHabitEditingSaveAction : AsyncAction {
    override val isRunning = false
    override fun invoke() = Unit
}
