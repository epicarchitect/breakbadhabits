package epicarchitect.breakbadhabits.screens.offers

import epicarchitect.breakbadhabits.infrastructure.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.runBlocking

object OfferInfosStateHolder {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val offerInfosFlow = AppDatabase.offerInfoDao.all()

    val offerInfos = offerInfosFlow.stateIn(
        scope = scope,
        started = SharingStarted.Eagerly,
        initialValue = runBlocking { offerInfosFlow.first() },
    )
}
