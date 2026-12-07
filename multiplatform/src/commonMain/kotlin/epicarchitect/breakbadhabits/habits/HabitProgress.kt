package epicarchitect.breakbadhabits.habits

import kotlin.time.Duration

const val HabitGoalDays = 90

private const val ResistanceEndDay = 7
private const val AdjustmentEndDay = 21
private const val RewiringEndDay = 45
private const val ConsolidationEndDay = 69

enum class HabitStage(val days: IntRange) {
    RESISTANCE(0 until ResistanceEndDay),
    ADJUSTMENT(ResistanceEndDay until AdjustmentEndDay),
    REWIRING(AdjustmentEndDay until RewiringEndDay),
    CONSOLIDATION(RewiringEndDay until ConsolidationEndDay),
    LIBERATION(ConsolidationEndDay until HabitGoalDays),
}

data class HabitProgress(
    val days: Int,
    val stage: HabitStage,
    val stageFraction: Float,
    val isComplete: Boolean,
)

val HabitProgress.currentDay: Int
    get() = (days + 1).coerceAtMost(HabitGoalDays)

val HabitProgress.currentStageDay: Int
    get() = (days - stage.days.first + 1).coerceIn(
        minimumValue = 1,
        maximumValue = stage.days.count(),
    )

fun habitProgress(duration: Duration): HabitProgress {
    val days = duration.inWholeDays.coerceIn(
        minimumValue = 0,
        maximumValue = HabitGoalDays.toLong(),
    ).toInt()
    val exactDays = duration.inWholeSeconds.toFloat() / 86_400f
    val stage = HabitStage.entries.last { days >= it.days.first }
    val stageFraction = ((exactDays - stage.days.first) / stage.days.count().toFloat())
        .coerceIn(minimumValue = 0f, maximumValue = 1f)

    return HabitProgress(
        days = days,
        stage = stage,
        stageFraction = stageFraction,
        isComplete = days >= HabitGoalDays,
    )
}
