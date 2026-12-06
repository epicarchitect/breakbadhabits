package epicarchitect.breakbadhabits.uikit

import androidx.compose.runtime.Composable
import epicarchitect.breakbadhabits.habits.HabitProgress
import epicarchitect.breakbadhabits.resources.Res
import epicarchitect.breakbadhabits.resources.habit_freedom
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource

fun HabitProgress.titleResource() =
    if (isComplete) Res.string.habit_freedom else stage.titleResource()

@Composable
fun HabitProgress.title() = stringResource(titleResource())

suspend fun HabitProgress.stageNameText() = getString(titleResource())
