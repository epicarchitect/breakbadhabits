package epicarchitect.breakbadhabits.screens.habits.editing

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import epicarchitect.breakbadhabits.database.Habit
import epicarchitect.breakbadhabits.habits.HabitIcons
import epicarchitect.breakbadhabits.infrastructure.AppDatabase
import epicarchitect.breakbadhabits.infrastructure.AppTimeZone
import epicarchitect.breakbadhabits.settings.AppSettingsStateHolder
import epicarchitect.breakbadhabits.uikit.retain
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TransitionHandler
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant
import kotlin.uuid.Uuid

class HabitEditingScreenState(
    val initialHabit: Habit?,
    initialNotificationsEnabled: Boolean,
) {
    var habitNameValue by mutableStateOf(
        initialHabit?.name.orEmpty().let { name ->
            TextFieldValue(text = name, selection = TextRange(name.length))
        },
    )
    var habitName: String
        get() = habitNameValue.text
        set(value) {
            habitNameValue = TextFieldValue(
                text = value,
                selection = TextRange(value.length),
            )
        }
    var selectedIconId by mutableIntStateOf(initialHabit?.iconId ?: HabitIcons.DefaultIconId)
    var lastEventDate by mutableStateOf<LocalDate?>(null)
    var lastEventTime by mutableStateOf<LocalTime?>(null)
    var notificationsEnabled by mutableStateOf(initialNotificationsEnabled)
}

internal fun HabitEditingScreenState.resolveLastEventTime(now: Instant): Instant? = lastEventDate?.let { date ->
    val nowDateTime = now.toLocalDateTime(AppTimeZone)
    val time = lastEventTime
        ?: if (date == nowDateTime.date) nowDateTime.time else LocalTime(hour = 23, minute = 59)
    LocalDateTime(date = date, time = time).toInstant(
        timeZone = AppTimeZone,
        onTransition = TransitionHandler.USE_OFFSET_BEFORE,
    )
}

@Composable
fun rememberHabitEditingScreenState(habitId: Uuid?): HabitEditingScreenState? = if (habitId == null) {
    rememberSaveable(
        saver = habitEditingScreenStateSaver(
            initialHabit = null,
            initialNotificationsEnabled = false,
        ),
    ) {
        HabitEditingScreenState(
            initialHabit = null,
            initialNotificationsEnabled = false,
        )
    }
} else {
    val habit = retain(habitId) {
        AppDatabase.habitsDao.habitById(habitId)
    }
    val settings = AppSettingsStateHolder.appSettings.collectAsStateWithLifecycle().value
    if (habit == null) {
        null
    } else {
        val initialNotificationsEnabled = habit.id in settings.habitsWithNotificationsEnabled
        rememberSaveable(
            habit,
            saver = habitEditingScreenStateSaver(
                initialHabit = habit,
                initialNotificationsEnabled = initialNotificationsEnabled,
            ),
        ) {
            HabitEditingScreenState(
                initialHabit = habit,
                initialNotificationsEnabled = initialNotificationsEnabled,
            )
        }
    }
}

internal fun habitEditingScreenStateSaver(
    initialHabit: Habit?,
    initialNotificationsEnabled: Boolean,
): Saver<HabitEditingScreenState, List<Any>> = Saver(
    save = { state ->
        listOf(
            state.habitName,
            state.selectedIconId,
            state.lastEventDate?.toString().orEmpty(),
            state.lastEventTime?.toString().orEmpty(),
            state.notificationsEnabled,
        )
    },
    restore = { savedValues ->
        HabitEditingScreenState(
            initialHabit = initialHabit,
            initialNotificationsEnabled = initialNotificationsEnabled,
        ).apply {
            habitName = savedValues[0] as String
            selectedIconId = savedValues[1] as Int
            lastEventDate = (savedValues[2] as String).takeIf { it.isNotEmpty() }?.let { LocalDate.parse(it) }
            lastEventTime = (savedValues[3] as String).takeIf { it.isNotEmpty() }?.let { LocalTime.parse(it) }
            notificationsEnabled = savedValues[4] as Boolean
        }
    },
)
