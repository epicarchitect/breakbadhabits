package epicarchitect.breakbadhabits.url

import android.content.ActivityNotFoundException
import android.content.Intent
import androidx.core.net.toUri
import epicarchitect.breakbadhabits.infrastructure.analyticsOperator
import epicarchitect.breakbadhabits.infrastructure.application

actual fun openUrl(url: String) {
    try {
        application.startActivity(
            Intent(Intent.ACTION_VIEW, url.toUri())
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    } catch (exception: ActivityNotFoundException) {
        analyticsOperator.logError(exception)
    } catch (exception: SecurityException) {
        analyticsOperator.logError(exception)
    }
}
