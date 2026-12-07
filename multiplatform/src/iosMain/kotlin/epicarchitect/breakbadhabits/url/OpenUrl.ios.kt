package epicarchitect.breakbadhabits.url

import epicarchitect.breakbadhabits.infrastructure.analyticsOperator
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSURL
import platform.UIKit.UIApplication

@OptIn(ExperimentalForeignApi::class)
actual fun openUrl(url: String) {
    val nsUrl = NSURL.URLWithString(url)
    val opened = nsUrl != null && UIApplication.sharedApplication.openURL(nsUrl)
    if (opened.not()) {
        analyticsOperator.logError(IllegalStateException("Failed to open url: $url"))
    }
}
