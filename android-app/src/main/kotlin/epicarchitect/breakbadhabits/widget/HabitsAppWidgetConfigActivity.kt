package epicarchitect.breakbadhabits.widget

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.core.view.WindowCompat
import androidx.lifecycle.lifecycleScope
import epicarchitect.breakbadhabits.R
import epicarchitect.breakbadhabits.infrastructure.PremiumStore
import epicarchitect.breakbadhabits.screens.habits.widgets.creation.HabitWidgetCreationRoot
import kotlinx.coroutines.launch

class HabitsAppWidgetConfigActivity : ComponentActivity() {

    override fun onStart() {
        super.onStart()
        lifecycleScope.launch {
            PremiumStore.restorePurchases()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        setTheme(R.style.App_Theme)
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.isStatusBarContrastEnforced = false
        window.isNavigationBarContrastEnforced = false
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
        }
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
            HabitWidgetCreationRoot(
                systemWidgetId = systemWidgetId,
                onDone = {
                    setResult(
                        RESULT_OK,
                        Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, systemWidgetId),
                    )
                    finish()
                },
                onCancel = {
                    setResult(RESULT_CANCELED)
                    finish()
                },
            )
        }
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (isFinishing.not()) {
            setResult(RESULT_CANCELED)
            finish()
        }
    }
}
