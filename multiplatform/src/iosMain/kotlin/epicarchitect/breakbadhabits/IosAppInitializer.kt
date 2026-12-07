package epicarchitect.breakbadhabits

import androidx.compose.ui.window.ComposeUIViewController
import epicarchitect.breakbadhabits.analytics.IosAnalytics
import epicarchitect.breakbadhabits.appupdate.UnavailableAppUpdateHandler
import epicarchitect.breakbadhabits.database.IosAppDatabaseFactory
import epicarchitect.breakbadhabits.export.IosDataExporter
import epicarchitect.breakbadhabits.infrastructure.analyticsOperator
import epicarchitect.breakbadhabits.infrastructure.appDatabaseFactory
import epicarchitect.breakbadhabits.infrastructure.appUpdateHandler
import epicarchitect.breakbadhabits.infrastructure.dataExporter
import epicarchitect.breakbadhabits.infrastructure.premiumStore
import epicarchitect.breakbadhabits.infrastructure.reviewPrompter
import epicarchitect.breakbadhabits.premium.UnavailablePremiumStore
import epicarchitect.breakbadhabits.review.UnavailableReviewPrompt
import epicarchitect.breakbadhabits.screens.root.RootScreen
import platform.UIKit.UIViewController

@Suppress("unused")
class IosAppInitializer {
    fun initialize() {
        appDatabaseFactory = IosAppDatabaseFactory()
        analyticsOperator = IosAnalytics
        premiumStore = UnavailablePremiumStore
        reviewPrompter = UnavailableReviewPrompt
        appUpdateHandler = UnavailableAppUpdateHandler
        dataExporter = IosDataExporter()
    }
}

@Suppress("unused")
fun createAppViewController(): UIViewController = ComposeUIViewController {
    RootScreen()
}
