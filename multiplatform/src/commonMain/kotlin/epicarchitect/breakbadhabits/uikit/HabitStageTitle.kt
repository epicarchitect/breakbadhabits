package epicarchitect.breakbadhabits.uikit

import epicarchitect.breakbadhabits.habits.HabitStage
import epicarchitect.breakbadhabits.resources.Res
import epicarchitect.breakbadhabits.resources.habit_stage_adjustment
import epicarchitect.breakbadhabits.resources.habit_stage_consolidation
import epicarchitect.breakbadhabits.resources.habit_stage_liberation
import epicarchitect.breakbadhabits.resources.habit_stage_resistance
import epicarchitect.breakbadhabits.resources.habit_stage_rewiring

fun HabitStage.titleResource() = when (this) {
    HabitStage.RESISTANCE -> Res.string.habit_stage_resistance
    HabitStage.ADJUSTMENT -> Res.string.habit_stage_adjustment
    HabitStage.REWIRING -> Res.string.habit_stage_rewiring
    HabitStage.CONSOLIDATION -> Res.string.habit_stage_consolidation
    HabitStage.LIBERATION -> Res.string.habit_stage_liberation
}
