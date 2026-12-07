package epicarchitect.breakbadhabits.review

import epicarchitect.breakbadhabits.database.HabitWithLastEvent
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

private const val REVIEW_PROMPT_MINIMUM_EVENT_RECORDS = 2L
private val ReviewPromptMinimumInstallAge = 3.days
private val ReviewPromptMinimumAbstinence = 1.days
private val ReviewPromptCooldown = 120.days

fun canRequestReview(
    now: Instant,
    installTime: Instant,
    lastRequestTime: Instant?,
    habits: List<HabitWithLastEvent>,
    eventRecordsCount: Long,
): Boolean = now - installTime >= ReviewPromptMinimumInstallAge &&
    (lastRequestTime == null || now - lastRequestTime >= ReviewPromptCooldown) &&
    habits.isNotEmpty() &&
    eventRecordsCount >= REVIEW_PROMPT_MINIMUM_EVENT_RECORDS &&
    habits.any { habitWithLastEvent ->
        habitWithLastEvent.lastEventEndTime?.let { lastEventEndTime ->
            now - lastEventEndTime >= ReviewPromptMinimumAbstinence
        } ?: false
    }
