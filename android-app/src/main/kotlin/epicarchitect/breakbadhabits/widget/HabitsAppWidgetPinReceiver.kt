package epicarchitect.breakbadhabits.widget

import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.database.sqlite.SQLiteException
import android.util.Log
import epicarchitect.breakbadhabits.database.HabitWidget
import epicarchitect.breakbadhabits.infrastructure.AnalyticsOperator
import epicarchitect.breakbadhabits.infrastructure.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlin.uuid.Uuid

internal const val HabitWidgetHabitIdsExtra =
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

        val habitIds = intent.getStringArrayListExtra(HabitWidgetHabitIdsExtra)
            ?.map(Uuid::parse)
            .orEmpty()

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val existingWidget = AppDatabase.habitWidgetDao
                    .widgetBySystemId(widgetSystemId)
                AppDatabase.habitWidgetDao.save(
                    HabitWidget(
                        systemId = widgetSystemId,
                        habitIds = habitIds,
                    ).apply {
                        id = existingWidget?.id ?: 0
                    },
                )
                HabitsAppWidgetProvider.sendUpdateBroadcast(context)
            } catch (exception: SQLiteException) {
                Log.w("HabitsAppWidget", "Failed to configure widget $widgetSystemId", exception)
                AnalyticsOperator.logError(exception)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
