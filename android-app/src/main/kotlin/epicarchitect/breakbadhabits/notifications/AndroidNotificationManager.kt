package epicarchitect.breakbadhabits.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import epicarchitect.breakbadhabits.R
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.datetime.TimeZoneContext
import kotlinx.datetime.TransitionHandler
import kotlinx.datetime.toInstant
import android.app.NotificationManager as SystemNotificationManager
import epicarchitect.breakbadhabits.notifications.NotificationManager as InfrastructureNotificationManager

internal const val ProgressNotificationChannelId = "progress_notifications"

internal fun ensureProgressNotificationChannel(context: Context) {
    val manager = context.getSystemService(SystemNotificationManager::class.java)
    manager.createNotificationChannel(
        NotificationChannel(
            ProgressNotificationChannelId,
            context.getString(R.string.notification_channel_name),
            SystemNotificationManager.IMPORTANCE_HIGH,
        ),
    )
}

class AndroidNotificationManager(
    private val context: Context,
) : InfrastructureNotificationManager {

    private val systemNotificationManager =
        context.getSystemService(SystemNotificationManager::class.java)
    private val alarmManager = context.getSystemService(AlarmManager::class.java)
    private val mutex = Mutex()

    private var permissionLauncher: ActivityResultLauncher<String>? = null
    private var permissionResult: CompletableDeferred<Boolean>? = null

    override val canPostNotifications: StateFlow<Boolean>
        field = MutableStateFlow(false)

    init {
        ensureProgressNotificationChannel(context)
        refresh()
    }

    fun attach(activity: ComponentActivity) {
        permissionLauncher = activity.registerForActivityResult(
            ActivityResultContracts.RequestPermission(),
        ) { granted ->
            refresh()
            permissionResult?.complete(granted)
            permissionResult = null
        }
    }

    fun detach() {
        permissionLauncher = null
    }

    fun refresh() {
        val channel = systemNotificationManager.getNotificationChannel(ProgressNotificationChannelId)
        val canPost = systemNotificationManager.areNotificationsEnabled() &&
            channel?.importance != SystemNotificationManager.IMPORTANCE_NONE
        canPostNotifications.value = canPost
    }

    override suspend fun askPostNotifications() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val permissionGranted = context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
            if (canPostNotifications.value.not() && permissionGranted.not()) {
                mutex.withLock {
                    permissionLauncher?.let { launcher ->
                        val result = CompletableDeferred<Boolean>()
                        permissionResult = result
                        launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        result.await()
                    }
                }
            }
        }
        refresh()
    }

    override suspend fun openNotificationSettings() {
        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }

    override suspend fun schedule(request: NotificationRequest) {
        val targetEpochMillis = request.dateTime
            .toInstant(
                timeZone = TimeZoneContext.System.currentTimeZone(),
                onTransition = TransitionHandler.USE_OFFSET_BEFORE,
            )
            .toEpochMilliseconds()
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            request.id,
            Intent(context, NotificationReceiver::class.java).apply {
                putExtra(NotificationReceiver.ExtraNotificationId, request.notificationId)
                putExtra(NotificationReceiver.ExtraHabitId, request.habitId)
                putExtra(NotificationReceiver.ExtraTitle, request.title)
                putExtra(NotificationReceiver.ExtraBody, request.body)
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        alarmManager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            targetEpochMillis,
            pendingIntent,
        )
    }

    override suspend fun cancel(ids: List<Int>) {
        ids.forEach { id ->
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                id,
                Intent(context, NotificationReceiver::class.java),
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
            )
            if (pendingIntent != null) {
                alarmManager.cancel(pendingIntent)
                pendingIntent.cancel()
            }
        }
    }

    override suspend fun cancelDelivered(ids: List<Int>) {
        ids.forEach(systemNotificationManager::cancel)
    }
}
