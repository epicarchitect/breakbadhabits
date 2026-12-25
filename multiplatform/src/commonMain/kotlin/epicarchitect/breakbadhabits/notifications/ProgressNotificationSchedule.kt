package epicarchitect.breakbadhabits.notifications

import epicarchitect.breakbadhabits.database.HabitWithLastEvent
import epicarchitect.breakbadhabits.habits.HabitStage
import epicarchitect.breakbadhabits.resources.Res
import epicarchitect.breakbadhabits.resources.progress_notification_adjustment_body
import epicarchitect.breakbadhabits.resources.progress_notification_consolidation_body
import epicarchitect.breakbadhabits.resources.progress_notification_goal_body
import epicarchitect.breakbadhabits.resources.progress_notification_goal_title
import epicarchitect.breakbadhabits.resources.progress_notification_liberation_body
import epicarchitect.breakbadhabits.resources.progress_notification_rewiring_body
import epicarchitect.breakbadhabits.resources.progress_notification_stage_title
import epicarchitect.breakbadhabits.uikit.titleResource
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.TransitionHandler
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.getString
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant
import kotlin.uuid.Uuid

const val MaxScheduledProgressNotifications = 64

private val DeliveryTime = LocalTime(hour = 12, minute = 0)

enum class ProgressNotificationEvent(val days: Int) {
    ADJUSTMENT(7),
    REWIRING(21),
    CONSOLIDATION(45),
    LIBERATION(69),
    GOAL(90),
}

data class ScheduledProgressNotification(
    val habitId: Uuid,
    val event: ProgressNotificationEvent,
    val dateTime: LocalDateTime,
)

internal fun progressNotificationId(
    habitId: Uuid,
    event: ProgressNotificationEvent,
): Int = "$habitId:${event.name}".hashCode()

fun scheduledProgressNotifications(
    habits: List<HabitWithLastEvent>,
    habitsWithNotificationsEnabled: Set<Uuid>,
    now: Instant,
    timeZone: TimeZone,
): List<ScheduledProgressNotification> = buildList {
    habits.forEach { habitWithLastEvent ->
        val habitId = habitWithLastEvent.habit.id
        if (habitId !in habitsWithNotificationsEnabled) return@forEach
        val lastEventEndTime = habitWithLastEvent.lastEventEndTime ?: return@forEach

        ProgressNotificationEvent.entries.forEach { event ->
            val dateTime = notificationDateTime(
                transitionTime = lastEventEndTime + event.days.days,
                timeZone = timeZone,
            )
            val targetInstant = dateTime.toInstant(
                timeZone = timeZone,
                onTransition = TransitionHandler.USE_OFFSET_BEFORE,
            )
            if (targetInstant > now) {
                add(
                    ScheduledProgressNotification(
                        habitId = habitId,
                        event = event,
                        dateTime = dateTime,
                    ),
                )
            }
        }
    }
}.sortedBy { it.dateTime }.take(MaxScheduledProgressNotifications)

private fun notificationDateTime(
    transitionTime: Instant,
    timeZone: TimeZone,
): LocalDateTime {
    val localTransition = transitionTime.toLocalDateTime(timeZone)
    val date = if (localTransition.time <= DeliveryTime) {
        localTransition.date
    } else {
        localTransition.date.plus(
            value = 1,
            unit = DateTimeUnit.DAY,
        )
    }
    return LocalDateTime(
        date = date,
        time = DeliveryTime,
    )
}

suspend fun ProgressNotificationEvent.title(): String = when (this) {
    ProgressNotificationEvent.GOAL -> getString(Res.string.progress_notification_goal_title)
    ProgressNotificationEvent.ADJUSTMENT -> stageTitle(HabitStage.ADJUSTMENT)
    ProgressNotificationEvent.REWIRING -> stageTitle(HabitStage.REWIRING)
    ProgressNotificationEvent.CONSOLIDATION -> stageTitle(HabitStage.CONSOLIDATION)
    ProgressNotificationEvent.LIBERATION -> stageTitle(HabitStage.LIBERATION)
}

suspend fun ProgressNotificationEvent.body(): String = getString(
    when (this) {
        ProgressNotificationEvent.ADJUSTMENT -> Res.string.progress_notification_adjustment_body
        ProgressNotificationEvent.REWIRING -> Res.string.progress_notification_rewiring_body
        ProgressNotificationEvent.CONSOLIDATION -> Res.string.progress_notification_consolidation_body
        ProgressNotificationEvent.LIBERATION -> Res.string.progress_notification_liberation_body
        ProgressNotificationEvent.GOAL -> Res.string.progress_notification_goal_body
    },
)

private suspend fun stageTitle(stage: HabitStage): String = getString(
    resource = Res.string.progress_notification_stage_title,
    formatArgs = arrayOf(getString(stage.titleResource())),
)
