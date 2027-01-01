package epicarchitect.breakbadhabits.habits

import epicarchitect.breakbadhabits.infrastructure.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.runBlocking

object HabitsStateHolder {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val habitsWithLastEventFlow = AppDatabase.habitsDao.habitsWithLastEvent()

    val habitsWithLastEvent = habitsWithLastEventFlow.stateIn(
        scope = scope,
        started = SharingStarted.Eagerly,
        initialValue = runBlocking { habitsWithLastEventFlow.first() },
    )
}
