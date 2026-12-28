package epicarchitect.breakbadhabits.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.util.Log
import epicarchitect.breakbadhabits.MainActivity
import epicarchitect.breakbadhabits.infrastructure.AnalyticsOperator
import epicarchitect.breakbadhabits.infrastructure.AppDatabase
import epicarchitect.breakbadhabits.infrastructure.PremiumStore
import epicarchitect.breakbadhabits.premium.PremiumState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class HabitsAppWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        manager: AppWidgetManager,
        widgetSystemIds: IntArray,
    ) {
        super.onUpdate(context, manager, widgetSystemIds)

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                PremiumStore.premiumState.first { it != PremiumState.Loading }
                val premium = PremiumStore.premiumState.value

                updateHabitsAppWidgets(
                    context = context,
                    manager = manager,
                    widgets = AppDatabase.habitsWidgetDao.habitsWidgets().first(),
                    habitsWithLastEvent = AppDatabase.habitsDao.habitsWithLastEvent().first(),
                    isPremium = premium is PremiumState.Active,
                    widgetSystemIds = widgetSystemIds,
                )
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (exception: Exception) {
                Log.w("HabitsAppWidget", "Failed to update widgets", exception)
                AnalyticsOperator.logError(exception)
            } finally {
                pendingResult.finish()
            }
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        widgetSystemId: Int,
        newOptions: Bundle,
    ) {
        super.onAppWidgetOptionsChanged(
            context,
            appWidgetManager,
            widgetSystemId,
            newOptions,
        )
        sendUpdateBroadcast(context)
    }

    override fun onDeleted(
        context: Context,
        widgetSystemIds: IntArray,
    ) {
        super.onDeleted(context, widgetSystemIds)

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                widgetSystemIds.forEach { widgetSystemId ->
                    try {
                        AppDatabase.habitsWidgetDao.deleteBySystemId(widgetSystemId)
                    } catch (cancellation: CancellationException) {
                        throw cancellation
                    } catch (exception: Exception) {
                        Log.w("HabitsAppWidget", "Failed to delete widget $widgetSystemId", exception)
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        fun sendUpdateBroadcast(context: Context) {
            val component = ComponentName(context, HabitsAppWidgetProvider::class.java)
            val widgetSystemIds = AppWidgetManager.getInstance(context)
                .getAppWidgetIds(component)
            if (widgetSystemIds.isNotEmpty()) {
                context.sendBroadcast(
                    Intent(AppWidgetManager.ACTION_APPWIDGET_UPDATE).apply {
                        this.component = component
                        putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, widgetSystemIds)
                    },
                )
            }
        }
    }
}

internal fun mainActivityPendingIntent(
    context: Context,
    requestCode: Int,
    mutable: Boolean,
): PendingIntent = PendingIntent.getActivity(
    context,
    requestCode,
    Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or
            Intent.FLAG_ACTIVITY_CLEAR_TOP or
            Intent.FLAG_ACTIVITY_SINGLE_TOP
    },
    (if (mutable) PendingIntent.FLAG_MUTABLE else PendingIntent.FLAG_IMMUTABLE) or
        PendingIntent.FLAG_UPDATE_CURRENT,
)

internal fun widgetConfigPendingIntent(
    context: Context,
    widgetSystemId: Int,
): PendingIntent = PendingIntent.getActivity(
    context,
    widgetSystemId,
    Intent(context, HabitsAppWidgetConfigActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetSystemId)
    },
    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
)
