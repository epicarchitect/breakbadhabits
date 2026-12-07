package epicarchitect.breakbadhabits.habits

import epicarchitect.breakbadhabits.uikit.titleResource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours

class HabitProgressTest {

    @Test
    fun zeroDurationStartsResistanceStage() {
        val progress = habitProgress(Duration.ZERO)

        assertEquals(expected = 0, actual = progress.days)
        assertEquals(expected = HabitStage.RESISTANCE, actual = progress.stage)
        assertEquals(expected = 0f, actual = progress.stageFraction)
        assertFalse(progress.isComplete)
    }

    @Test
    fun stageBoundariesUseNextStage() {
        assertEquals(expected = HabitStage.ADJUSTMENT, actual = habitProgress(7.days).stage)
        assertEquals(expected = HabitStage.REWIRING, actual = habitProgress(21.days).stage)
        assertEquals(expected = HabitStage.CONSOLIDATION, actual = habitProgress(45.days).stage)
        assertEquals(expected = HabitStage.LIBERATION, actual = habitProgress(69.days).stage)
    }

    @Test
    fun stageFractionIsRelativeToStage() {
        val progress = habitProgress(7.days + 12.hours)

        assertEquals(expected = 0.5f / 14f, actual = progress.stageFraction, absoluteTolerance = 0.0001f)
    }

    @Test
    fun goalIsCompleteAtNinetyDays() {
        val progress = habitProgress(90.days)

        assertEquals(expected = 90, actual = progress.days)
        assertEquals(expected = HabitStage.LIBERATION, actual = progress.stage)
        assertEquals(expected = 1f, actual = progress.stageFraction)
        assertTrue(progress.isComplete)
    }

    @Test
    fun durationAboveGoalIsClamped() {
        val progress = habitProgress(120.days)

        assertEquals(expected = HabitGoalDays, actual = progress.days)
        assertEquals(expected = HabitStage.LIBERATION, actual = progress.stage)
        assertEquals(expected = 1f, actual = progress.stageFraction)
        assertTrue(progress.isComplete)
    }

    @Test
    fun negativeDurationIsClampedToStart() {
        val progress = habitProgress((-1).days)

        assertEquals(expected = 0, actual = progress.days)
        assertEquals(expected = HabitStage.RESISTANCE, actual = progress.stage)
        assertEquals(expected = 0f, actual = progress.stageFraction)
    }

    @Test
    fun currentDayStartsFromOne() {
        assertEquals(expected = 1, actual = habitProgress(Duration.ZERO).currentDay)
        assertEquals(expected = 1, actual = habitProgress(4.hours).currentDay)
        assertEquals(expected = 2, actual = habitProgress(1.days).currentDay)
    }

    @Test
    fun currentDayIsClampedAtGoal() {
        assertEquals(expected = 90, actual = habitProgress(89.days).currentDay)
        assertEquals(expected = HabitGoalDays, actual = habitProgress(90.days).currentDay)
        assertEquals(expected = HabitGoalDays, actual = habitProgress(120.days).currentDay)
    }

    @Test
    fun currentStageDayStartsFromOne() {
        assertEquals(expected = 1, actual = habitProgress(Duration.ZERO).currentStageDay)
        assertEquals(expected = 7, actual = habitProgress(6.days).currentStageDay)
        assertEquals(expected = 1, actual = habitProgress(7.days).currentStageDay)
        assertEquals(expected = 1, actual = habitProgress(21.days).currentStageDay)
        assertEquals(expected = 14, actual = habitProgress(34.days).currentStageDay)
    }

    @Test
    fun currentStageDayIsClampedAtStageEnd() {
        assertEquals(expected = 21, actual = habitProgress(89.days).currentStageDay)
        assertEquals(expected = 24, actual = habitProgress(68.days).currentStageDay)
    }

    @Test
    fun incompleteProgressUsesStageTitle() {
        assertEquals(
            expected = "habit_stage_liberation",
            actual = habitProgress(89.days).titleResource().key,
        )
    }

    @Test
    fun completedProgressUsesFreedomTitle() {
        assertEquals(
            expected = "habit_freedom",
            actual = habitProgress(90.days).titleResource().key,
        )
    }
}
