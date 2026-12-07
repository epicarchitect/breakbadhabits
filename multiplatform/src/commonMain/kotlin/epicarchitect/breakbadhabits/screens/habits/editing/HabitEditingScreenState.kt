package epicarchitect.breakbadhabits.screens.habits.editing

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import epicarchitect.breakbadhabits.database.Habit
import epicarchitect.breakbadhabits.habits.HabitEventRecordTimeRangeError
import epicarchitect.breakbadhabits.habits.HabitIcons
import epicarchitect.breakbadhabits.habits.HabitNewNameError
import epicarchitect.breakbadhabits.infrastructure.AppDatabase
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.uuid.Uuid

class HabitEditingScreenState(val initialHabit: Habit?) {
    var habitName by mutableStateOf(initialHabit?.name.orEmpty())
    var habitNameError by mutableStateOf<HabitNewNameError?>(null)
    var selectedIconId by mutableIntStateOf(initialHabit?.iconId ?: HabitIcons.DEFAULT_ICON_ID)
    var lastEventDate by mutableStateOf<LocalDate?>(null)
    var lastEventTime by mutableStateOf<LocalTime?>(null)
    var lastEventError by mutableStateOf<HabitEventRecordTimeRangeError?>(null)
}

@Composable
fun rememberHabitEditingScreenState(habitId: Uuid?): HabitEditingScreenState? = if (habitId == null) {
    remember {
        HabitEditingScreenState(initialHabit = null)
    }
} else {
    val habit = remember {
        AppDatabase.habitsDao.habitById(habitId)
    }.collectAsState(null).value
    habit?.let {
        remember(it) {
            HabitEditingScreenState(initialHabit = it)
        }
    }
}
