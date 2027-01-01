package epicarchitect.breakbadhabits.settings

import epicarchitect.breakbadhabits.infrastructure.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.runBlocking

object AppSettingsStateHolder {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val appSettingsFlow = AppDatabase.appSettingsDao.appSettings()

    val appSettings = appSettingsFlow.stateIn(
        scope = scope,
        started = SharingStarted.Eagerly,
        initialValue = runBlocking { appSettingsFlow.first() },
    )
}
