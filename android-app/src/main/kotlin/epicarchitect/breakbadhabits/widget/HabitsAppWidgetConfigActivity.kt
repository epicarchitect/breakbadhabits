package epicarchitect.breakbadhabits.widget

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.lifecycle.lifecycleScope
import epicarchitect.breakbadhabits.applyAppWindowChrome
import epicarchitect.breakbadhabits.infrastructure.PremiumStore
import epicarchitect.breakbadhabits.screens.habits.widgets.creation.HabitsWidgetCreationHost
import kotlinx.coroutines.launch

class HabitsAppWidgetConfigActivity : ComponentActivity() {

    override fun onStart() {
        super.onStart()
        lifecycleScope.launch {
            PremiumStore.restorePurchases()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        applyAppWindowChrome()
        setResult(RESULT_CANCELED)

        val systemWidgetId = intent.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID,
        )
        if (systemWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }

        setContent {
            HabitsWidgetCreationHost(
                systemWidgetId = systemWidgetId,
                onDone = {
                    setResult(
                        RESULT_OK,
                        Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, systemWidgetId),
                    )
                    finish()
                },
                onCancel = {
                    finish()
                },
            )
        }
    }
}
