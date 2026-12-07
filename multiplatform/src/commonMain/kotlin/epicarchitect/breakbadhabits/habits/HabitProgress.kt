package epicarchitect.breakbadhabits.habits

import kotlin.time.Duration

const val HABIT_GOAL_DAYS = 90

private const val RESISTANCE_END_DAY = 7
private const val ADJUSTMENT_END_DAY = 21
private const val REWIRING_END_DAY = 45
private const val CONSOLIDATION_END_DAY = 69

enum class HabitStage(val days: IntRange) {
    RESISTANCE(0 until RESISTANCE_END_DAY),
    ADJUSTMENT(RESISTANCE_END_DAY until ADJUSTMENT_END_DAY),
    REWIRING(ADJUSTMENT_END_DAY until REWIRING_END_DAY),
    CONSOLIDATION(REWIRING_END_DAY until CONSOLIDATION_END_DAY),
    LIBERATION(CONSOLIDATION_END_DAY until HABIT_GOAL_DAYS),
}

data class HabitProgress(
    val days: Int,
    val stage: HabitStage,
    val stageFraction: Float,
    val isComplete: Boolean,
)

val HabitProgress.currentDay: Int
    get() = (days + 1).coerceAtMost(HABIT_GOAL_DAYS)

val HabitProgress.currentStageDay: Int
    get() = (days - stage.days.first + 1).coerceIn(1, stage.days.count())

fun habitProgress(duration: Duration): HabitProgress {
    val days = duration.inWholeDays.coerceIn(0, HABIT_GOAL_DAYS.toLong()).toInt()
    val exactDays = duration.inWholeSeconds.toFloat() / 86_400f
    val stage = HabitStage.entries.last { days >= it.days.first }
    val stageFraction = ((exactDays - stage.days.first) / stage.days.count().toFloat())
        .coerceIn(0f, 1f)

    return HabitProgress(
        days = days,
        stage = stage,
        stageFraction = stageFraction,
        isComplete = days >= HABIT_GOAL_DAYS,
    )
}
