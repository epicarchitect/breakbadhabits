@file:Suppress("MagicNumber")

package epicarchitect.breakbadhabits.screens.habits.editing

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import epicarchitect.breakbadhabits.database.Habit
import epicarchitect.breakbadhabits.habits.HabitIcon
import epicarchitect.breakbadhabits.habits.HabitIcons
import epicarchitect.breakbadhabits.habits.HabitsRules
import epicarchitect.breakbadhabits.habits.checkHabitEventRecordTimeRange
import epicarchitect.breakbadhabits.habits.checkHabitNewName
import epicarchitect.breakbadhabits.infrastructure.AppDatabase
import epicarchitect.breakbadhabits.infrastructure.AppTimeZone
import epicarchitect.breakbadhabits.resources.Res
import epicarchitect.breakbadhabits.resources.cancel
import epicarchitect.breakbadhabits.resources.habit_editing_apply
import epicarchitect.breakbadhabits.resources.habit_editing_name_required
import epicarchitect.breakbadhabits.resources.habit_editing_save
import epicarchitect.breakbadhabits.resources.habit_editing_templates_title
import epicarchitect.breakbadhabits.resources.habit_editing_title_editing
import epicarchitect.breakbadhabits.resources.habit_editing_title_new
import epicarchitect.breakbadhabits.resources.habit_icon_title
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
import epicarchitect.breakbadhabits.screens.root.LocalNavBackStack
import epicarchitect.breakbadhabits.uikit.AdaptiveContent
import epicarchitect.breakbadhabits.uikit.AppBackButton
import epicarchitect.breakbadhabits.uikit.AppTopBar
import epicarchitect.breakbadhabits.uikit.AsyncAction
import epicarchitect.breakbadhabits.uikit.AsyncPrimaryButton
import epicarchitect.breakbadhabits.uikit.Dialog
import epicarchitect.breakbadhabits.uikit.PreviewTheme
import epicarchitect.breakbadhabits.uikit.SingleSelectionGrid
import epicarchitect.breakbadhabits.uikit.rememberAsyncAction
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Clock
import kotlin.time.Instant
import kotlin.uuid.Uuid

@Composable
fun HabitEditingScreen(habitId: Uuid?) {
    val state = rememberHabitEditingScreenState(habitId)
    if (state != null) {
        val navBackStack = LocalNavBackStack.current
        var showDeletion by remember { mutableStateOf(false) }
        val editingHabitId = state.initialHabit?.id
        val saveAction = rememberHabitEditingSaveAction(
            state = state,
            onSave = { navBackStack.removeLastOrNull() },
        )
        if (showDeletion && editingHabitId != null) {
            HabitDeletionDialog(
                habitId = editingHabitId,
                onDismiss = { showDeletion = false },
                onDelete = {
                    while (navBackStack.size > 1) navBackStack.removeLastOrNull()
                },
            )
        }

        HabitEditingScreenContent(
            state = state,
            isNew = habitId == null,
            saveAction = saveAction,
            onBack = { navBackStack.removeLastOrNull() },
            onDelete = { showDeletion = true },
        )
    }
}

@Composable
internal fun HabitEditingScreenContent(
    state: HabitEditingScreenState,
    isNew: Boolean,
    saveAction: AsyncAction,
    onBack: () -> Unit,
    onDelete: () -> Unit,
) {
    var showIconPicker by remember { mutableStateOf(false) }
    var showTemplates by remember { mutableStateOf(false) }
    var nameTemplateApplyRequest by remember { mutableIntStateOf(0) }
    val focusManager = LocalFocusManager.current
    val templates = habitTemplates().toImmutableList()

    if (showIconPicker) {
        HabitIconPickerDialog(
            selectedIconId = state.selectedIconId,
            onDismiss = { showIconPicker = false },
            onSelect = {
                state.selectedIconId = it.id
                showIconPicker = false
            },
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
            },
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .imePadding(),
    ) {
        HabitEditingTopBar(isNew = isNew, onBack = onBack, onDelete = onDelete)
        HabitEditingBody(
            state = state,
            isNew = isNew,
            nameTemplateApplyRequest = nameTemplateApplyRequest,
            onIconClick = { showIconPicker = true },
            onTemplatesClick = { showTemplates = true },
        )
        HabitEditingBottomBar(state = state, isNew = isNew, saveAction = saveAction)
    }
}

@Composable
private fun HabitEditingTopBar(
    isNew: Boolean,
    onBack: () -> Unit,
    onDelete: () -> Unit,
) {
    AppTopBar(
        title = stringResource(
            if (isNew) {
                Res.string.habit_editing_title_new
            } else {
                Res.string.habit_editing_title_editing
            },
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
                        tint = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
    )
}

@Composable
private fun ColumnScope.HabitEditingBody(
    state: HabitEditingScreenState,
    isNew: Boolean,
    nameTemplateApplyRequest: Int,
    onIconClick: () -> Unit,
    onTemplatesClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .weight(1f)
            .fillMaxWidth(),
    ) {
        AdaptiveContent(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(
                    start = 16.dp,
                    end = 16.dp,
                    top = 4.dp,
                ),
            ) {
                HabitFields(
                    state = state,
                    isNew = isNew,
                    nameTemplateApplyRequest = nameTemplateApplyRequest,
                    onIconClick = onIconClick,
                    onTemplatesClick = onTemplatesClick,
                )
                if (isNew) {
                    LastEventSection(
                        state = state,
                        dateTimeZone = AppTimeZone,
                    )
                }
            }
        }
    }
}

@Composable
private fun HabitEditingBottomBar(
    state: HabitEditingScreenState,
    isNew: Boolean,
    saveAction: AsyncAction,
) {
    AdaptiveContent(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            if (isNew && state.habitName.isBlank()) {
                Text(
                    modifier = Modifier.fillMaxWidth(),
                    text = stringResource(Res.string.habit_editing_name_required),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(6.dp))
            }
            AsyncPrimaryButton(
                modifier = Modifier.fillMaxWidth(),
                action = saveAction,
                text = stringResource(Res.string.habit_editing_save),
                enabled = isNew.not() || state.habitName.isNotBlank(),
            )
        }
    }
}

@Composable
private fun habitTemplates(): List<HabitTemplate> = listOf(
    HabitTemplate(iconId = 0, title = stringResource(Res.string.habit_template_smoking)),
    HabitTemplate(iconId = 6, title = stringResource(Res.string.habit_template_alcohol)),
    HabitTemplate(iconId = 8, title = stringResource(Res.string.habit_template_coffee)),
    HabitTemplate(iconId = 12, title = stringResource(Res.string.habit_template_sweets)),
    HabitTemplate(iconId = 26, title = stringResource(Res.string.habit_template_fastfood)),
    HabitTemplate(iconId = 1, title = stringResource(Res.string.habit_template_phone)),
    HabitTemplate(iconId = 9, title = stringResource(Res.string.habit_template_social)),
    HabitTemplate(iconId = 20, title = stringResource(Res.string.habit_template_games)),
    HabitTemplate(iconId = 25, title = stringResource(Res.string.habit_template_scrolling)),
    HabitTemplate(iconId = 3, title = stringResource(Res.string.habit_template_shopping)),
    HabitTemplate(iconId = 5, title = stringResource(Res.string.habit_template_night_eating)),
    HabitTemplate(iconId = 23, title = stringResource(Res.string.habit_template_energy_drinks)),
)

@Composable
private fun rememberHabitEditingSaveAction(
    state: HabitEditingScreenState,
    onSave: () -> Unit,
): AsyncAction {
    return rememberAsyncAction {
        state.habitNameError = checkHabitNewName(
            newName = state.habitName,
            initialName = state.initialHabit?.name,
            maxLength = HabitsRules.MaxHabitNameLength,
            nameIsExists = { AppDatabase.habitsDao.countWithName(it) > 0L },
        )
        if (state.habitNameError != null) {
            return@rememberAsyncAction
        }
        val now = Clock.System.now()
        val eventTime = state.resolveLastEventTime(now)
        state.lastEventError = eventTime?.let {
            checkHabitEventRecordTimeRange(timeRange = it..it, currentTime = now)
        }
        if (state.lastEventError != null) {
            return@rememberAsyncAction
        }
        val habitId = state.initialHabit?.id ?: Uuid.generateV7()
        if (state.initialHabit != null) {
            AppDatabase.habitsDao.update(
                id = habitId,
                name = state.habitName.trim(),
                iconId = state.selectedIconId,
            )
        } else {
            AppDatabase.habitsDao.insert(
                id = habitId,
                name = state.habitName.trim(),
                iconId = state.selectedIconId,
            )
            eventTime?.let { time ->
                AppDatabase.habitEventRecordsDao.insert(
                    id = Uuid.generateV7(),
                    habitId = habitId,
                    startTime = time,
                    endTime = time,
                    eventCount = 1,
                    comment = "",
                )
            }
        }
        onSave()
    }
}

private fun HabitEditingScreenState.resolveLastEventTime(now: Instant): Instant? = lastEventDate?.let { date ->
    val nowDateTime = now.toLocalDateTime(AppTimeZone)
    val time = lastEventTime
        ?: if (date == nowDateTime.date) nowDateTime.time else LocalTime(hour = 23, minute = 59)
    LocalDateTime(date = date, time = time).toInstant(AppTimeZone)
}

@Composable
internal fun HabitIconPickerDialog(
    selectedIconId: Int,
    onDismiss: () -> Unit,
    onSelect: (HabitIcon) -> Unit,
) {
    var pendingIconId by remember { mutableIntStateOf(selectedIconId) }
    Dialog(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .widthIn(max = 360.dp)
                .heightIn(max = 560.dp)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
        ) {
            Text(
                text = stringResource(Res.string.habit_icon_title),
                style = MaterialTheme.typography.titleLarge,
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
                        contentDescription = null,
                    )
                },
            )
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                TextButton(
                    onClick = onDismiss,
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
                ) {
                    Text(text = stringResource(Res.string.cancel))
                }
                TextButton(
                    onClick = { onSelect(HabitIcons.getById(pendingIconId)) },
                ) {
                    Text(text = stringResource(Res.string.habit_editing_apply))
                }
            }
        }
    }
}

@Composable
internal fun HabitTemplatesDialog(
    templates: ImmutableList<HabitTemplate>,
    onDismiss: () -> Unit,
    onApply: (HabitTemplate) -> Unit,
) {
    var selectedTemplate by remember { mutableStateOf<HabitTemplate?>(null) }
    Dialog(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .widthIn(max = 360.dp)
                .heightIn(max = 560.dp)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
        ) {
            Text(
                text = stringResource(Res.string.habit_editing_templates_title),
                style = MaterialTheme.typography.titleLarge,
            )
            Spacer(Modifier.height(12.dp))
            templates.chunked(2).forEach { rowTemplates ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    rowTemplates.forEach { template ->
                        TemplateCard(
                            modifier = Modifier.weight(1f),
                            template = template,
                            selected = selectedTemplate == template,
                            onClick = { selectedTemplate = template },
                        )
                    }
                    if (rowTemplates.size == 1) {
                        Spacer(Modifier.weight(1f))
                    }
                }
                Spacer(Modifier.height(7.dp))
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(
                    onClick = onDismiss,
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
                ) {
                    Text(text = stringResource(Res.string.cancel))
                }
                TextButton(
                    enabled = selectedTemplate != null,
                    onClick = { selectedTemplate?.let(onApply) },
                ) {
                    Text(text = stringResource(Res.string.habit_editing_apply))
                }
            }
        }
    }
}

@Composable
private fun TemplateCard(
    template: HabitTemplate,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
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
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outlineVariant
            },
        ),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                modifier = Modifier.size(16.dp),
                imageVector = HabitIcons.getById(template.iconId).imageVector,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = template.title,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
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
            onDelete = {},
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
                lastEventDate = LocalDate(year = 2026, month = 11, day = 28)
                lastEventTime = LocalTime(hour = 16, minute = 16)
            }
        }
        HabitEditingScreenContent(
            state = state,
            isNew = true,
            saveAction = PreviewIdleHabitEditingSaveAction,
            onBack = {},
            onDelete = {},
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
                    iconId = 0,
                ),
            )
        }
        HabitEditingScreenContent(
            state = state,
            isNew = false,
            saveAction = PreviewIdleHabitEditingSaveAction,
            onBack = {},
            onDelete = {},
        )
    }
}

@Preview(widthDp = 360, heightDp = 750, name = "HabitTemplatesDialog")
@Composable
private fun HabitTemplatesDialogPreview() {
    PreviewTheme {
        HabitTemplatesDialog(
            templates = persistentListOf(
                HabitTemplate(iconId = 0, title = "Smoking"),
                HabitTemplate(iconId = 23, title = "Energy drinks"),
                HabitTemplate(iconId = 25, title = "Scrolling"),
                HabitTemplate(iconId = 12, title = "Sweets"),
            ),
            onDismiss = {},
            onApply = {},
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
            onSelect = {},
        )
    }
}

private object PreviewIdleHabitEditingSaveAction : AsyncAction {
    override val isRunning = false
    override fun invoke() = Unit
}
