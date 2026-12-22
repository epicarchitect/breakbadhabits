package epicarchitect.breakbadhabits

import androidx.activity.ComponentActivity
import androidx.core.view.WindowCompat

internal fun ComponentActivity.applyAppWindowChrome() {
    WindowCompat.setDecorFitsSystemWindows(window, false)
    WindowCompat.getInsetsController(window, window.decorView).apply {
        isAppearanceLightStatusBars = false
        isAppearanceLightNavigationBars = false
    }
}
