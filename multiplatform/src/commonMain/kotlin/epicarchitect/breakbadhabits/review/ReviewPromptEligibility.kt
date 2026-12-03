package epicarchitect.breakbadhabits.review

import epicarchitect.breakbadhabits.database.HabitWithLastEvent
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

private const val ReviewPromptMinimumEventRecords = 2L
private val ReviewPromptMinimumInstallAge = 3.days
private val ReviewPromptMinimumAbstinence = 1.days
private val ReviewPromptCooldown = 120.days

fun canRequestReview(
    now: Instant,
    installTime: Instant,
    lastRequestTime: Instant?,
    habits: List<HabitWithLastEvent>,
    eventRecordsCount: Long
): Boolean {
    if (now - installTime < ReviewPromptMinimumInstallAge) return false
    if (lastRequestTime != null && now - lastRequestTime < ReviewPromptCooldown) return false
    if (habits.isEmpty()) return false
    if (eventRecordsCount < ReviewPromptMinimumEventRecords) return false

    return habits.any { habitWithLastEvent ->
        habitWithLastEvent.lastEventEndTime?.let { lastEventEndTime ->
            now - lastEventEndTime >= ReviewPromptMinimumAbstinence
        } ?: false
    }
}
