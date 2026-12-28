package epicarchitect.breakbadhabits.widget

import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import epicarchitect.breakbadhabits.widget.miui.isMiuiPinningBlocked
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlin.uuid.Uuid
import android.appwidget.AppWidgetManager as SystemAppWidgetManager

class AndroidAppWidgetManager(
    private val context: Context,
) : AppWidgetManager {

    private val systemManager = SystemAppWidgetManager.getInstance(context)

    override val isAvailable: StateFlow<Boolean>
        field = MutableStateFlow(isRequestPinAppWidgetSupported())

    override fun refresh() {
        isAvailable.value = isRequestPinAppWidgetSupported()
    }

    private fun isRequestPinAppWidgetSupported(): Boolean =
        systemManager.isRequestPinAppWidgetSupported && !isMiuiPinningBlocked(context)

    override fun requestPin(habitIds: List<Uuid>) {
        check(isAvailable.value) { "Widget pinning is not supported" }

        val successCallback = PendingIntent.getBroadcast(
            context,
            0,
            Intent(context, HabitsAppWidgetPinReceiver::class.java).apply {
                putStringArrayListExtra(
                    HabitsWidgetHabitIdsExtra,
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
