package epicarchitect.breakbadhabits.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

private val RescheduleActions = setOf(
    Intent.ACTION_BOOT_COMPLETED,
    Intent.ACTION_TIME_CHANGED,
    Intent.ACTION_TIMEZONE_CHANGED,
)

class NotificationRescheduleReceiver : BroadcastReceiver() {

    override fun onReceive(
        context: Context,
        intent: Intent,
    ) {
        if (intent.action !in RescheduleActions) return

        rescheduleProgressNotificationsAsync()
    }
}

internal fun BroadcastReceiver.rescheduleProgressNotificationsAsync() {
    val pendingResult = goAsync()
    CoroutineScope(Dispatchers.Default).launch {
        try {
            rescheduleProgressNotifications()
        } finally {
            pendingResult.finish()
        }
    }
}
