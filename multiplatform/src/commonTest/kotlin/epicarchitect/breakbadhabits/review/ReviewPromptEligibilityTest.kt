package epicarchitect.breakbadhabits.review

import epicarchitect.breakbadhabits.database.Habit
import epicarchitect.breakbadhabits.database.HabitWithLastEvent
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant
import kotlin.uuid.Uuid

class ReviewPromptEligibilityTest {
    private val now = Instant.fromEpochMilliseconds(1_800_000_000_000L)
    private val installTime = now - 30.days
    private val habit = Habit(
        id = Uuid.random(),
        name = "Smoking",
        iconId = 0,
    )

    @Test
    fun allowsAfterMinimumInstallEventsAndAbstinence() {
        assertTrue(
            canRequestReview(
                now = now,
                installTime = installTime,
                lastRequestTime = null,
                habits = listOf(
                    HabitWithLastEvent(
                        habit = habit,
                        lastEventEndTime = now - 2.days,
                    ),
                ),
                eventRecordsCount = 2L,
            ),
        )
    }

    @Test
    fun rejectsInstallYoungerThanThreeDays() {
        assertFalse(
            canRequestReview(
                now = now,
                installTime = now - 3.days + 1.hours,
                lastRequestTime = null,
                habits = listOf(
                    HabitWithLastEvent(
                        habit = habit,
                        lastEventEndTime = now - 2.days,
                    ),
                ),
                eventRecordsCount = 2L,
            ),
        )
    }

    @Test
    fun allowsExactlyThreeDaysOfInstallAge() {
        assertTrue(
            canRequestReview(
                now = now,
                installTime = now - 3.days,
                lastRequestTime = null,
                habits = listOf(
                    HabitWithLastEvent(
                        habit = habit,
                        lastEventEndTime = now - 2.days,
                    ),
                ),
                eventRecordsCount = 2L,
            ),
        )
    }

    @Test
    fun rejectsWhenCooldownIsActive() {
        assertFalse(
            canRequestReview(
                now = now,
                installTime = installTime,
                lastRequestTime = now - 119.days,
                habits = listOf(
                    HabitWithLastEvent(
                        habit = habit,
                        lastEventEndTime = now - 2.days,
                    ),
                ),
                eventRecordsCount = 2L,
            ),
        )
    }

    @Test
    fun allowsAfterCooldown() {
        assertTrue(
            canRequestReview(
                now = now,
                installTime = installTime,
                lastRequestTime = now - 120.days,
                habits = listOf(
                    HabitWithLastEvent(
                        habit = habit,
                        lastEventEndTime = now - 2.days,
                    ),
                ),
                eventRecordsCount = 2L,
            ),
        )
    }

    @Test
    fun rejectsWithoutHabits() {
        assertFalse(
            canRequestReview(
                now = now,
                installTime = installTime,
                lastRequestTime = null,
                habits = emptyList(),
                eventRecordsCount = 2L,
            ),
        )
    }

    @Test
    fun rejectsWithoutEnoughEventRecords() {
        assertFalse(
            canRequestReview(
                now = now,
                installTime = installTime,
                lastRequestTime = null,
                habits = listOf(
                    HabitWithLastEvent(
                        habit = habit,
                        lastEventEndTime = now - 2.days,
                    ),
                ),
                eventRecordsCount = 1L,
            ),
        )
    }

    @Test
    fun rejectsHabitWithoutEvents() {
        assertFalse(
            canRequestReview(
                now = now,
                installTime = installTime,
                lastRequestTime = null,
                habits = listOf(
                    HabitWithLastEvent(
                        habit = habit,
                        lastEventEndTime = null,
                    ),
                ),
                eventRecordsCount = 2L,
            ),
        )
    }

    @Test
    fun rejectsFreshSlip() {
        assertFalse(
            canRequestReview(
                now = now,
                installTime = installTime,
                lastRequestTime = null,
                habits = listOf(
                    HabitWithLastEvent(
                        habit = habit,
                        lastEventEndTime = now - 23.hours,
                    ),
                ),
                eventRecordsCount = 2L,
            ),
        )
    }

    @Test
    fun allowsAtLeastOneHabitWithDayOfAbstinence() {
        assertTrue(
            canRequestReview(
                now = now,
                installTime = installTime,
                lastRequestTime = null,
                habits = listOf(
                    HabitWithLastEvent(
                        habit = habit,
                        lastEventEndTime = now - 1.hours,
                    ),
                    HabitWithLastEvent(
                        habit = Habit(
                            id = Uuid.random(),
                            name = "Alcohol",
                            iconId = 1,
                        ),
                        lastEventEndTime = now - 1.days,
                    ),
                ),
                eventRecordsCount = 3L,
            ),
        )
    }
}
