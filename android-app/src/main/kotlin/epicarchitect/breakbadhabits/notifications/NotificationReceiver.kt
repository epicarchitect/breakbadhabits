package epicarchitect.breakbadhabits.notifications

import android.Manifest
import android.app.Notification
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import epicarchitect.breakbadhabits.MainActivity
import epicarchitect.breakbadhabits.R
import android.app.NotificationManager as SystemNotificationManager

private const val NotificationRequestCodeOffset = 10_000

class NotificationReceiver : BroadcastReceiver() {

    override fun onReceive(
        context: Context,
        intent: Intent,
    ) {
        val notificationId = intent.getIntExtra(ExtraNotificationId, 0)
        val title = intent.getStringExtra(ExtraTitle)
        val body = intent.getStringExtra(ExtraBody)
        if (!intent.hasExtra(ExtraNotificationId) || title == null || body == null) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        ensureProgressNotificationChannel(context)
        val contentIntent = PendingIntent.getActivity(
            context,
            NotificationRequestCodeOffset + notificationId,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra(MainActivity.ExtraHabitId, intent.getStringExtra(ExtraHabitId))
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val notification = Notification.Builder(context, ProgressNotificationChannelId)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(Notification.BigTextStyle().bigText(body))
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .build()
        context.getSystemService(SystemNotificationManager::class.java)
            .notify(notificationId, notification)
        rescheduleProgressNotificationsAsync()
    }

    companion object {
        const val ExtraNotificationId = "notification_id"
        const val ExtraHabitId = "notification_habit_id"
        const val ExtraTitle = "notification_title"
        const val ExtraBody = "notification_body"
    }
}
