package epicarchitect.breakbadhabits.screens.habits.editing

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import epicarchitect.breakbadhabits.database.Habit
import epicarchitect.breakbadhabits.habits.HabitIcons
import epicarchitect.breakbadhabits.infrastructure.AppDatabase
import epicarchitect.breakbadhabits.infrastructure.AppTimeZone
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
    remember {
        HabitEditingScreenState(
            initialHabit = null,
            initialNotificationsEnabled = false,
        )
    }
} else {
    val habit = remember {
        AppDatabase.habitsDao.habitById(habitId)
    }.collectAsState(null).value
    val settings = remember {
        AppDatabase.appSettingsDao.appSettings()
    }.collectAsState(null).value
    if (habit == null || settings == null) {
        null
    } else {
        remember(habit) {
            HabitEditingScreenState(
                initialHabit = habit,
                initialNotificationsEnabled = habit.id in settings.habitsWithNotificationsEnabled,
            )
        }
    }
}
