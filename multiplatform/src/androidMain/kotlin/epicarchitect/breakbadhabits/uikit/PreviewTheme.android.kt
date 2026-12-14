package epicarchitect.breakbadhabits.uikit

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import epicarchitect.breakbadhabits.infrastructure.Application
import android.app.Application as AndroidApplication

@Composable
actual fun PreviewTheme(content: @Composable () -> Unit) {
    val context = LocalContext.current.applicationContext
    Application = remember(context) { PreviewApplication(context) }
    PreviewThemeContent(content)
}

private class PreviewApplication(context: Context) : AndroidApplication() {
    init {
        attachBaseContext(context)
    }
}
