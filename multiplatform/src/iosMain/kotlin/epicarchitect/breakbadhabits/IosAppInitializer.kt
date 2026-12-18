package epicarchitect.breakbadhabits

import androidx.compose.ui.window.ComposeUIViewController
import epicarchitect.breakbadhabits.analytics.IosAnalytics
import epicarchitect.breakbadhabits.appupdate.UnavailableAppUpdateHandler
import epicarchitect.breakbadhabits.database.IosAppDatabaseFactory
import epicarchitect.breakbadhabits.export.IosDataExporter
import epicarchitect.breakbadhabits.infrastructure.AnalyticsOperator
import epicarchitect.breakbadhabits.infrastructure.AppBuildConfig
import epicarchitect.breakbadhabits.infrastructure.AppDatabaseFactory
import epicarchitect.breakbadhabits.infrastructure.AppUpdateHandler
import epicarchitect.breakbadhabits.infrastructure.AppWidgetManager
import epicarchitect.breakbadhabits.infrastructure.DataExporter
import epicarchitect.breakbadhabits.infrastructure.IosAppBuildConfig
import epicarchitect.breakbadhabits.infrastructure.PremiumStore
import epicarchitect.breakbadhabits.infrastructure.ReviewPrompter
import epicarchitect.breakbadhabits.premium.UnavailablePremiumStore
import epicarchitect.breakbadhabits.review.UnavailableReviewPrompt
import epicarchitect.breakbadhabits.screens.root.RootScreen
import epicarchitect.breakbadhabits.widget.UnavailableAppWidgetManager
import platform.UIKit.UIViewController

@Suppress("unused")
class IosAppInitializer {
    fun initialize() {
        AppDatabaseFactory = IosAppDatabaseFactory()
        AnalyticsOperator = IosAnalytics
        PremiumStore = UnavailablePremiumStore
        ReviewPrompter = UnavailableReviewPrompt
        AppUpdateHandler = UnavailableAppUpdateHandler
        DataExporter = IosDataExporter()
        AppWidgetManager = UnavailableAppWidgetManager
        AppBuildConfig = IosAppBuildConfig()
    }
}

@Suppress("unused")
fun createAppViewController(): UIViewController = ComposeUIViewController {
    RootScreen()
}
