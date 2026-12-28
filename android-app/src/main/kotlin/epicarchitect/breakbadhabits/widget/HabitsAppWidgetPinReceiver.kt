package epicarchitect.breakbadhabits.widget

import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import epicarchitect.breakbadhabits.database.saveWidget
import epicarchitect.breakbadhabits.infrastructure.AnalyticsOperator
import epicarchitect.breakbadhabits.infrastructure.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlin.uuid.Uuid

internal const val HabitsWidgetHabitIdsExtra =
    "epicarchitect.breakbadhabits.widget.HABIT_IDS"

class HabitsAppWidgetPinReceiver : BroadcastReceiver() {

    override fun onReceive(
        context: Context,
        intent: Intent,
    ) {
        val widgetSystemId = intent.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID,
        )
        if (widgetSystemId == AppWidgetManager.INVALID_APPWIDGET_ID) return

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val habitIds = intent.getStringArrayListExtra(HabitsWidgetHabitIdsExtra)
                    ?.map(Uuid::parse)
                    .orEmpty()
                AppDatabase.habitsWidgetDao.saveWidget(
                    systemId = widgetSystemId,
                    habitIds = habitIds,
                )
                HabitsAppWidgetProvider.sendUpdateBroadcast(context)
            } catch (exception: Exception) {
                Log.w("HabitsAppWidget", "Failed to configure widget $widgetSystemId", exception)
                AnalyticsOperator.logError(exception)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
