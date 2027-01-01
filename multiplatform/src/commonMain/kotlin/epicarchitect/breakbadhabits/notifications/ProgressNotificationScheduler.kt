package epicarchitect.breakbadhabits.notifications

import epicarchitect.breakbadhabits.database.AppSettings
import epicarchitect.breakbadhabits.database.HabitWithLastEvent
import epicarchitect.breakbadhabits.habits.HabitsStateHolder
import epicarchitect.breakbadhabits.infrastructure.AppDatabase
import epicarchitect.breakbadhabits.infrastructure.NotificationManager
import epicarchitect.breakbadhabits.settings.AppSettingsStateHolder
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.datetime.TimeZoneContext
import kotlin.time.Clock
import kotlin.uuid.Uuid

private val rescheduleMutex = Mutex()

suspend fun observeProgressNotifications() {
    combine(
        AppSettingsStateHolder.appSettings,
        HabitsStateHolder.habitsWithLastEvent,
        ::rescheduleProgressNotifications,
    ).collect()
}

suspend fun rescheduleProgressNotifications() {
    val settings = AppDatabase.appSettingsDao.get()
    val habits = AppDatabase.habitsDao.habitsWithLastEvent().first()
    rescheduleProgressNotifications(
        settings = settings,
        habits = habits,
    )
}

private suspend fun rescheduleProgressNotifications(
    settings: AppSettings,
    habits: List<HabitWithLastEvent>,
) = rescheduleMutex.withLock {
    val schedule = scheduledProgressNotifications(
        habits = habits,
        habitsWithNotificationsEnabled = settings.habitsWithNotificationsEnabled.toSet(),
        now = Clock.System.now(),
        timeZone = TimeZoneContext.System.currentTimeZone(),
    )

    NotificationManager.cancel(ids = (0 until MaxScheduledProgressNotifications).toList())
    schedule.forEachIndexed { index, notification ->
        NotificationManager.schedule(
            request = NotificationRequest(
                id = index,
                notificationId = progressNotificationId(
                    habitId = notification.habitId,
                    event = notification.event,
                ),
                habitId = notification.habitId.toString(),
                title = notification.event.title(),
                body = notification.event.body(),
                dateTime = notification.dateTime,
            ),
        )
    }
}

suspend fun updateProgressNotificationsEnabled(
    habitId: Uuid,
    enabled: Boolean,
) {
    val settings = AppDatabase.appSettingsDao.get()
    val habitsWithNotificationsEnabled = settings.habitsWithNotificationsEnabled
    val updatedHabitIds = if (enabled) {
        (habitsWithNotificationsEnabled + habitId).distinct()
    } else {
        habitsWithNotificationsEnabled - habitId
    }
    if (updatedHabitIds != habitsWithNotificationsEnabled) {
        AppDatabase.appSettingsDao.save(
            settings.copy(habitsWithNotificationsEnabled = updatedHabitIds),
        )
    }
    if (!enabled) {
        NotificationManager.cancelDelivered(
            ids = ProgressNotificationEvent.entries.map { event ->
                progressNotificationId(habitId = habitId, event = event)
            },
        )
    }
}
