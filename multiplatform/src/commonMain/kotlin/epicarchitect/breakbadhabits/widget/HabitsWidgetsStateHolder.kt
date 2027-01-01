package epicarchitect.breakbadhabits.widget

import epicarchitect.breakbadhabits.infrastructure.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.runBlocking

object HabitsWidgetsStateHolder {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val habitsWidgetsFlow = AppDatabase.habitsWidgetDao.habitsWidgets()

    val habitsWidgets = habitsWidgetsFlow.stateIn(
        scope = scope,
        started = SharingStarted.Eagerly,
        initialValue = runBlocking { habitsWidgetsFlow.first() },
    )
}
