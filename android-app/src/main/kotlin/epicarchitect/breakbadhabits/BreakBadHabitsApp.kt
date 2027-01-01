package epicarchitect.breakbadhabits

import android.app.Application
import epicarchitect.breakbadhabits.analytics.AppMetricaAnalyticsOperator
import epicarchitect.breakbadhabits.appupdate.AppUpdateHandlerImpl
import epicarchitect.breakbadhabits.database.AndroidAppDatabaseFactory
import epicarchitect.breakbadhabits.export.AndroidDataExporter
import epicarchitect.breakbadhabits.habits.HabitsStateHolder
import epicarchitect.breakbadhabits.infrastructure.AnalyticsOperator
import epicarchitect.breakbadhabits.infrastructure.AndroidAppBuildConfig
import epicarchitect.breakbadhabits.infrastructure.AppBuildConfig
import epicarchitect.breakbadhabits.infrastructure.AppDatabaseFactory
import epicarchitect.breakbadhabits.infrastructure.AppUpdateHandler
import epicarchitect.breakbadhabits.infrastructure.AppWidgetManager
import epicarchitect.breakbadhabits.infrastructure.Application
import epicarchitect.breakbadhabits.infrastructure.DataExporter
import epicarchitect.breakbadhabits.infrastructure.NotificationManager
import epicarchitect.breakbadhabits.infrastructure.PremiumStore
import epicarchitect.breakbadhabits.infrastructure.ReviewPrompter
import epicarchitect.breakbadhabits.infrastructure.TargetStore
import epicarchitect.breakbadhabits.notifications.AndroidNotificationManager
import epicarchitect.breakbadhabits.notifications.observeProgressNotifications
import epicarchitect.breakbadhabits.premium.PremiumState
import epicarchitect.breakbadhabits.premium.PurchasePlatform
import epicarchitect.breakbadhabits.remoteconfig.RemoteConfigStore
import epicarchitect.breakbadhabits.review.ReviewPlatform
import epicarchitect.breakbadhabits.widget.AndroidAppWidgetManager
import epicarchitect.breakbadhabits.widget.HabitsWidgetsStateHolder
import epicarchitect.breakbadhabits.widget.updateHabitsAppWidgets
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.launch
import android.appwidget.AppWidgetManager as SystemAppWidgetManager

private const val TargetStoreProperty = "target_store"

class BreakBadHabitsApp : Application() {

    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        Application = this
        AppDatabaseFactory = AndroidAppDatabaseFactory(context = this)
        AnalyticsOperator = AppMetricaAnalyticsOperator(application = this)
        PremiumStore = PurchasePlatform.create()
        DataExporter = AndroidDataExporter(
            context = this,
        )
        ReviewPrompter = ReviewPlatform.create()
        AppUpdateHandler = AppUpdateHandlerImpl()
        AppWidgetManager = AndroidAppWidgetManager(context = this)
        AppBuildConfig = AndroidAppBuildConfig(
            application = this,
            targetStore = when (BuildConfig.TARGET_STORE) {
                "googleplay" -> TargetStore.GooglePlay
                "rustore" -> TargetStore.RuStore
                else -> error("Unknown target store: ${BuildConfig.TARGET_STORE}")
            },
        )
        NotificationManager = AndroidNotificationManager(context = this)
        AnalyticsOperator.setUserProperty(
            name = TargetStoreProperty,
            value = BuildConfig.TARGET_STORE,
        )
        applicationScope.launch {
            RemoteConfigStore.refresh()
        }
        applicationScope.launch {
            observeProgressNotifications()
        }
        observeHabitsWidgets()
    }

    private fun observeHabitsWidgets() {
        combine(
            HabitsWidgetsStateHolder.habitsWidgets,
            HabitsStateHolder.habitsWithLastEvent,
            PremiumStore.premiumState,
        ) { widgets, habits, premiumState ->
            if (premiumState !is PremiumState.Loading) {
                updateHabitsAppWidgets(
                    context = this@BreakBadHabitsApp,
                    manager = SystemAppWidgetManager.getInstance(this@BreakBadHabitsApp),
                    widgets = widgets,
                    habitsWithLastEvent = habits,
                    isPremium = premiumState is PremiumState.Active,
                    widgetSystemIds = null,
                )
            }
        }.launchIn(applicationScope)
    }
}
