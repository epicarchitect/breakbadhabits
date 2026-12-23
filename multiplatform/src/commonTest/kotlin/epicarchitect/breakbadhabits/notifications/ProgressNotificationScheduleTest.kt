package epicarchitect.breakbadhabits.notifications

import epicarchitect.breakbadhabits.database.Habit
import epicarchitect.breakbadhabits.database.HabitWithLastEvent
import epicarchitect.breakbadhabits.habits.HabitGoalDays
import epicarchitect.breakbadhabits.habits.HabitStage
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZoneContext
import kotlinx.datetime.TransitionHandler
import kotlinx.datetime.toInstant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlin.uuid.Uuid

class ProgressNotificationScheduleTest {

    private val timeZone = TimeZoneContext.System.get("Europe/Moscow")
    private val habitId = Uuid.random()

    private val morning = LocalTime(hour = 8, minute = 0)
    private val noon = LocalTime(hour = 12, minute = 0)
    private val lateEvening = LocalTime(hour = 23, minute = 40)
    private val afternoon = LocalTime(hour = 13, minute = 0)
    private val lateMorning = LocalTime(hour = 10, minute = 0)

    private val january1 = LocalDate(year = 2026, month = 1, day = 1)
    private val january8 = LocalDate(year = 2026, month = 1, day = 8)
    private val january9 = LocalDate(year = 2026, month = 1, day = 9)
    private val january22 = LocalDate(year = 2026, month = 1, day = 22)
    private val april1 = LocalDate(year = 2026, month = 4, day = 1)
    private val previousYearJanuary1 = LocalDate(year = 2025, month = 1, day = 1)
    private val nextYearJanuary1 = LocalDate(year = 2027, month = 1, day = 1)

    @Test
    fun eventDaysMatchHabitStagesAndGoal() {
        assertEquals(
            expected = listOf(
                HabitStage.ADJUSTMENT.days.first,
                HabitStage.REWIRING.days.first,
                HabitStage.CONSOLIDATION.days.first,
                HabitStage.LIBERATION.days.first,
                HabitGoalDays,
            ),
            actual = ProgressNotificationEvent.entries.map { it.days },
        )
    }

    @Test
    fun schedulesFiveEventsAtNoonWhenTransitionHappensBeforeNoon() {
        val lastEvent = localInstant(date = january1, time = morning)

        val schedule = scheduledProgressNotifications(
            habits = listOf(habitWithLastEvent(habitId, lastEvent)),
            habitsWithNotificationsEnabled = setOf(habitId),
            now = lastEvent,
            timeZone = timeZone,
        )

        assertEquals(
            expected = listOf(7, 21, 45, 69, 90),
            actual = schedule.map { it.event.days },
        )
        assertEquals(
            expected = LocalDateTime(date = january8, time = noon),
            actual = schedule.first().dateTime,
        )
        assertEquals(
            expected = LocalDateTime(date = april1, time = noon),
            actual = schedule.last().dateTime,
        )
    }

    @Test
    fun shiftsEveningTransitionToNextDayNoon() {
        val lastEvent = localInstant(date = january1, time = lateEvening)

        val schedule = scheduledProgressNotifications(
            habits = listOf(habitWithLastEvent(habitId, lastEvent)),
            habitsWithNotificationsEnabled = setOf(habitId),
            now = lastEvent,
            timeZone = timeZone,
        )

        assertEquals(
            expected = LocalDateTime(date = january9, time = noon),
            actual = schedule.first().dateTime,
        )
    }

    @Test
    fun skipsTransitionsWhoseNoonAlreadyPassed() {
        val lastEvent = localInstant(date = january1, time = morning)
        val now = localInstant(date = january22, time = afternoon)

        val schedule = scheduledProgressNotifications(
            habits = listOf(habitWithLastEvent(habitId, lastEvent)),
            habitsWithNotificationsEnabled = setOf(habitId),
            now = now,
            timeZone = timeZone,
        )

        assertEquals(
            expected = listOf(45, 69, 90),
            actual = schedule.map { it.event.days },
        )
    }

    @Test
    fun includesTransitionWhoseNoonIsStillAheadOnTheSameDay() {
        val lastEvent = localInstant(date = january1, time = morning)
        val now = localInstant(date = january22, time = lateMorning)

        val schedule = scheduledProgressNotifications(
            habits = listOf(habitWithLastEvent(habitId, lastEvent)),
            habitsWithNotificationsEnabled = setOf(habitId),
            now = now,
            timeZone = timeZone,
        )

        assertEquals(
            expected = listOf(21, 45, 69, 90),
            actual = schedule.map { it.event.days },
        )
    }

    @Test
    fun excludesDisabledHabitsAndHabitsWithoutEvents() {
        val lastEvent = localInstant(date = january1, time = morning)
        val disabledId = Uuid.random()
        val emptyId = Uuid.random()

        val schedule = scheduledProgressNotifications(
            habits = listOf(
                habitWithLastEvent(habitId, lastEvent),
                habitWithLastEvent(disabledId, lastEvent),
                HabitWithLastEvent(
                    habit = habit(emptyId),
                    lastEventEndTime = null,
                ),
            ),
            habitsWithNotificationsEnabled = setOf(habitId, emptyId),
            now = lastEvent,
            timeZone = timeZone,
        )

        assertEquals(expected = 5, actual = schedule.size)
        assertTrue(schedule.all { it.habitId == habitId })
    }

    @Test
    fun completedGoalSchedulesNothing() {
        val lastEvent = localInstant(date = previousYearJanuary1, time = morning)
        val now = localInstant(date = nextYearJanuary1, time = morning)

        val schedule = scheduledProgressNotifications(
            habits = listOf(habitWithLastEvent(habitId, lastEvent)),
            habitsWithNotificationsEnabled = setOf(habitId),
            now = now,
            timeZone = timeZone,
        )

        assertTrue(schedule.isEmpty())
    }

    @Test
    fun keepsNearestSixtyFourNotificationsWhenManyHabitsEnabled() {
        val lastEvent = localInstant(date = january1, time = morning)
        val habits = List(14) {
            habitWithLastEvent(Uuid.random(), lastEvent)
        }

        val schedule = scheduledProgressNotifications(
            habits = habits,
            habitsWithNotificationsEnabled = habits.mapTo(mutableSetOf()) { it.habit.id },
            now = lastEvent,
            timeZone = timeZone,
        )

        assertEquals(expected = MaxScheduledProgressNotifications, actual = schedule.size)
        assertEquals(
            expected = schedule.sortedBy { it.dateTime },
            actual = schedule,
        )
        assertEquals(
            expected = 8,
            actual = schedule.count { it.event == ProgressNotificationEvent.GOAL },
        )
        assertTrue(schedule.all { it.dateTime != LocalDateTime(date = april1, time = noon) || it.event.days == 90 })
    }

    private fun habit(id: Uuid) = Habit(
        id = id,
        name = "Habit",
        iconId = 0,
    )

    private fun habitWithLastEvent(
        id: Uuid,
        lastEventEndTime: Instant,
    ) = HabitWithLastEvent(
        habit = habit(id),
        lastEventEndTime = lastEventEndTime,
    )

    private fun localInstant(
        date: LocalDate,
        time: LocalTime,
    ) = LocalDateTime(date = date, time = time).toInstant(
        timeZone = timeZone,
        onTransition = TransitionHandler.USE_OFFSET_BEFORE,
    )
}
