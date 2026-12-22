package epicarchitect.breakbadhabits.uikit

import epicarchitect.breakbadhabits.habits.HabitProgress
import epicarchitect.breakbadhabits.resources.Res
import epicarchitect.breakbadhabits.resources.habit_freedom

fun HabitProgress.titleResource() = if (isComplete) Res.string.habit_freedom else stage.titleResource()
