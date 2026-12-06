package epicarchitect.breakbadhabits

import android.app.Application
import android.appwidget.AppWidgetManager
import epicarchitect.breakbadhabits.analytics.AppMetricaAnalyticsOperator
import epicarchitect.breakbadhabits.appupdate.AppUpdateHandlerImpl
import epicarchitect.breakbadhabits.database.AndroidAppDatabaseFactory
import epicarchitect.breakbadhabits.database.HabitWidget
import epicarchitect.breakbadhabits.database.HabitWithLastEvent
import epicarchitect.breakbadhabits.export.AndroidDataExporter
import epicarchitect.breakbadhabits.infrastructure.AnalyticsOperator
import epicarchitect.breakbadhabits.infrastructure.AppDatabase
import epicarchitect.breakbadhabits.infrastructure.AppDatabaseFactory
import epicarchitect.breakbadhabits.infrastructure.AppUpdateHandler
import epicarchitect.breakbadhabits.infrastructure.Application
import epicarchitect.breakbadhabits.infrastructure.DataExporter
import epicarchitect.breakbadhabits.infrastructure.PremiumStore
import epicarchitect.breakbadhabits.infrastructure.ReviewPrompter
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
        Application = this
        AppDatabaseFactory = AndroidAppDatabaseFactory(context = this)
        AnalyticsOperator = AppMetricaAnalyticsOperator(application = this)
        PremiumStore = PurchasePlatform.create()
        DataExporter = AndroidDataExporter(
            context = this
        )
        ReviewPrompter = ReviewPlatform.create()
        AppUpdateHandler = AppUpdateHandlerImpl()
        AnalyticsOperator.setUserProperty(TargetStore, BuildConfig.TARGET_STORE)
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
                PremiumStore.premiumState
            ) { widgets, habits, premiumState ->
                if (premiumState is PremiumState.Loading) return@combine null

                HabitWidgetsState(
                    widgets = widgets,
                    habits = habits,
                    isPremium = premiumState is PremiumState.Active
                )
            }.filterNotNull().collect { state ->
                updateHabitsAppWidgets(
                    context = this@BreakBadHabitsApp,
                    manager = AppWidgetManager.getInstance(this@BreakBadHabitsApp),
                    widgets = state.widgets,
                    habitsWithLastEvent = state.habits,
                    isPremium = state.isPremium
                )
            }
        }
    }
}

private data class HabitWidgetsState(
    val widgets: List<HabitWidget>,
    val habits: List<HabitWithLastEvent>,
    val isPremium: Boolean
)
