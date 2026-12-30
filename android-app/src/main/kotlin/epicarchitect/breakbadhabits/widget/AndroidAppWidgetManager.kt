package epicarchitect.breakbadhabits.widget

import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import epicarchitect.breakbadhabits.widget.miui.isMiuiPinningBlocked
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import android.appwidget.AppWidgetManager as SystemAppWidgetManager

class AndroidAppWidgetManager(private val context: Context) : AppWidgetManager {
    private val appWidgetManager = SystemAppWidgetManager.getInstance(context)

    override val isRequestPinAppWidgetSupported: StateFlow<Boolean>
        field = MutableStateFlow(isRequestPinSupported())

    override fun refresh() {
        isRequestPinAppWidgetSupported.value = isRequestPinSupported()
    }

    override fun requestPinHabitsWidget() {
        val success = appWidgetManager.requestPinAppWidget(
            ComponentName(context, HabitsAppWidgetProvider::class.java),
            null,
            PendingIntent.getActivity(
                context,
                0,
                Intent(context, HabitsAppWidgetConfigActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                },
                PendingIntent.FLAG_MUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            ),
        )

        check(success) { "Widget pinning is not supported" }
    }

    private fun isRequestPinSupported(): Boolean =
        appWidgetManager.isRequestPinAppWidgetSupported && !isMiuiPinningBlocked(context)
}
