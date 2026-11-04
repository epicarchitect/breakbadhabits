package epicarchitect.breakbadhabits

import androidx.compose.ui.window.ComposeUIViewController
import epicarchitect.breakbadhabits.analytics.IosAnalytics
import epicarchitect.breakbadhabits.database.IosAppDatabaseFactory
import epicarchitect.breakbadhabits.export.IosDataExporter
import epicarchitect.breakbadhabits.infrastructure.AnalyticsOperator
import epicarchitect.breakbadhabits.infrastructure.AppDatabaseFactory
import epicarchitect.breakbadhabits.infrastructure.DataExporter
import epicarchitect.breakbadhabits.infrastructure.PremiumStore
import epicarchitect.breakbadhabits.infrastructure.appVersion
import epicarchitect.breakbadhabits.premium.UnavailablePremiumStore
import epicarchitect.breakbadhabits.screens.root.RootScreen
import platform.Foundation.NSBundle
import platform.UIKit.UIViewController

@Suppress("unused")
class IosAppInitializer {
    fun initialize() {
        AppDatabaseFactory = IosAppDatabaseFactory()
        AnalyticsOperator = IosAnalytics
        PremiumStore = UnavailablePremiumStore
        DataExporter = IosDataExporter()
        val version = NSBundle.mainBundle
            .objectForInfoDictionaryKey("CFBundleShortVersionString") as? String ?: ""
        val build = NSBundle.mainBundle
            .objectForInfoDictionaryKey("CFBundleVersion") as? String ?: ""
        appVersion = if (version.isBlank() && build.isBlank()) "" else "$version ($build)"
    }
}

@Suppress("unused")
fun createAppViewController(): UIViewController = ComposeUIViewController {
    RootScreen()
}
