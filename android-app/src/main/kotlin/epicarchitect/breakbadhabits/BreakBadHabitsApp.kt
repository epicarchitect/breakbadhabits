package epicarchitect.breakbadhabits

import android.app.Application
import android.appwidget.AppWidgetManager
import epicarchitect.breakbadhabits.analytics.AppMetricaAnalyticsOperator
import epicarchitect.breakbadhabits.appupdate.AppUpdateHandlerImpl
import epicarchitect.breakbadhabits.database.AndroidAppDatabaseFactory
import epicarchitect.breakbadhabits.database.HabitWidget
import epicarchitect.breakbadhabits.database.HabitWithLastEvent
import epicarchitect.breakbadhabits.export.AndroidDataExporter
import epicarchitect.breakbadhabits.infrastructure.AppDatabase
import epicarchitect.breakbadhabits.infrastructure.analyticsOperator
import epicarchitect.breakbadhabits.infrastructure.appDatabaseFactory
import epicarchitect.breakbadhabits.infrastructure.appUpdateHandler
import epicarchitect.breakbadhabits.infrastructure.application
import epicarchitect.breakbadhabits.infrastructure.dataExporter
import epicarchitect.breakbadhabits.infrastructure.premiumStore
import epicarchitect.breakbadhabits.infrastructure.reviewPrompter
import epicarchitect.breakbadhabits.premium.PremiumState
import epicarchitect.breakbadhabits.premium.PurchasePlatform
import epicarchitect.breakbadhabits.remoteconfig.RemoteConfigStore
import epicarchitect.breakbadhabits.review.ReviewPlatform
import epicarchitect.breakbadhabits.widget.updateHabitsAppWidgets
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch

private const val TargetStore = "target_store"

class BreakBadHabitsApp : Application() {

    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        application = this
        appDatabaseFactory = AndroidAppDatabaseFactory(context = this)
        analyticsOperator = AppMetricaAnalyticsOperator(application = this)
        premiumStore = PurchasePlatform.create()
        dataExporter = AndroidDataExporter(
            context = this,
        )
        reviewPrompter = ReviewPlatform.create()
        appUpdateHandler = AppUpdateHandlerImpl()
        analyticsOperator.setUserProperty(name = TargetStore, value = BuildConfig.TARGET_STORE)
        applicationScope.launch {
            RemoteConfigStore.refresh()
        }
        observeHabitWidgets()
    }

    private fun observeHabitWidgets() {
        applicationScope.launch {
            combine(
                AppDatabase.habitWidgetDao.habitWidgets(),
                AppDatabase.habitsDao.habitsWithLastEvent(),
                premiumStore.premiumState,
            ) { widgets, habits, premiumState ->
                if (premiumState is PremiumState.Loading) return@combine null

                HabitWidgetsState(
                    widgets = widgets,
                    habits = habits,
                    isPremium = premiumState is PremiumState.Active,
                )
            }.filterNotNull().collect { state ->
                updateHabitsAppWidgets(
                    context = this@BreakBadHabitsApp,
                    manager = AppWidgetManager.getInstance(this@BreakBadHabitsApp),
                    widgets = state.widgets,
                    habitsWithLastEvent = state.habits,
                    isPremium = state.isPremium,
                    widgetSystemIds = null,
                )
            }
        }
    }
}

private data class HabitWidgetsState(
    val widgets: List<HabitWidget>,
    val habits: List<HabitWithLastEvent>,
    val isPremium: Boolean,
)
