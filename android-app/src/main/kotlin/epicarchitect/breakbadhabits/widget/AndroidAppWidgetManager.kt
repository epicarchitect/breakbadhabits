package epicarchitect.breakbadhabits.widget

import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.util.concurrent.atomic.AtomicInteger
import kotlin.uuid.Uuid
import android.appwidget.AppWidgetManager as SystemAppWidgetManager

class AndroidAppWidgetManager(
    private val context: Context,
) : AppWidgetManager {

    private val systemManager = SystemAppWidgetManager.getInstance(context)
    private val configureRequestCode = AtomicInteger()

    override val isAvailable: StateFlow<Boolean>
        field = MutableStateFlow(systemManager.isRequestPinAppWidgetSupported)

    override fun requestPin(habitIds: List<Uuid>) {
        check(isAvailable.value) { "Widget pinning is not supported" }

        val successCallback = PendingIntent.getBroadcast(
            context,
            configureRequestCode.incrementAndGet(),
            Intent(context, HabitsAppWidgetPinReceiver::class.java).apply {
                putStringArrayListExtra(
                    HabitWidgetHabitIdsExtra,
                    habitIds.mapTo(ArrayList(habitIds.size)) { it.toString() },
                )
            },
            PendingIntent.FLAG_MUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        check(
            systemManager.requestPinAppWidget(
                ComponentName(context, HabitsAppWidgetProvider::class.java),
                null,
                successCallback,
            ),
        ) { "Widget pinning is not supported" }
    }
}
