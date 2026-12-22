package epicarchitect.breakbadhabits.appupdate

import android.app.Activity
import epicarchitect.breakbadhabits.infrastructure.AnalyticsOperator
import epicarchitect.breakbadhabits.infrastructure.Application
import epicarchitect.breakbadhabits.url.RuStoreAppUrl
import epicarchitect.breakbadhabits.url.openUrl
import kotlinx.coroutines.launch
import ru.rustore.sdk.appupdate.listener.InstallStateUpdateListener
import ru.rustore.sdk.appupdate.manager.factory.RuStoreAppUpdateManagerFactory
import ru.rustore.sdk.appupdate.model.AppUpdateInfo
import ru.rustore.sdk.appupdate.model.AppUpdateOptions
import ru.rustore.sdk.appupdate.model.AppUpdateType
import ru.rustore.sdk.appupdate.model.InstallStatus
import ru.rustore.sdk.appupdate.model.UpdateAvailability
import ru.rustore.sdk.core.util.toSuspendResult
import kotlin.coroutines.cancellation.CancellationException

class AppUpdateHandlerImpl : AppUpdateHandlerBase() {
    private val manager = RuStoreAppUpdateManagerFactory.create(Application)
    private val flexibleUpdateOptions = AppUpdateOptions.Builder()
        .appUpdateType(AppUpdateType.FLEXIBLE)
        .build()

    private val installStateListener = InstallStateUpdateListener { state ->
        when (state.installStatus) {
            InstallStatus.DOWNLOADED -> {
                completeUpdate()
            }

            InstallStatus.FAILED, InstallStatus.DOWNLOAD_INTERRUPTED -> {
                unregisterListener()
                markStoreUpdateAvailable(true)
            }

            else -> Unit
        }
    }

    override fun handle() {
        coroutineScope.launch {
            try {
                val info = manager.getAppUpdateInfo().toSuspendResult().getOrThrow()
                when {
                    info.installStatus == InstallStatus.DOWNLOADED -> completeUpdate()

                    info.installStatus == InstallStatus.DOWNLOADING ||
                        info.installStatus == InstallStatus.PENDING ||
                        info.installStatus == InstallStatus.INSTALLING ||
                        info.updateAvailability ==
                        UpdateAvailability.DEVELOPER_TRIGGERED_UPDATE_IN_PROGRESS -> {
                        markStoreUpdateAvailable(false)
                        registerListener()
                    }

                    info.updateAvailability == UpdateAvailability.UPDATE_AVAILABLE &&
                        info.isUpdateTypeAllowed(AppUpdateType.FLEXIBLE) &&
                        canStartUpdate() -> {
                        markStoreUpdateAvailable(true)
                    }

                    else -> {
                        markStoreUpdateAvailable(false)
                    }
                }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (exception: Exception) {
                AnalyticsOperator.logError(exception)
                markStoreUpdateAvailable(false)
            }
        }
    }

    override fun requestUpdate() {
        if (!canStartUpdate()) return
        if (!isStoreUpdateAvailable()) {
            openUrl(RuStoreAppUrl)
            return
        }

        markStoreUpdateAvailable(false)
        coroutineScope.launch {
            try {
                val info = manager.getAppUpdateInfo().toSuspendResult().getOrThrow()
                if (info.updateAvailability == UpdateAvailability.UPDATE_AVAILABLE &&
                    info.isUpdateTypeAllowed(AppUpdateType.FLEXIBLE)
                ) {
                    startUpdate(info)
                }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (exception: Exception) {
                AnalyticsOperator.logError(exception)
                unregisterListener()
                markStoreUpdateAvailable(true)
            }
        }
    }

    private suspend fun startUpdate(info: AppUpdateInfo) {
        markStoreUpdateAvailable(false)
        registerListener()
        val resultCode = manager
            .startUpdateFlow(appUpdateInfo = info, appUpdateOptions = flexibleUpdateOptions)
            .toSuspendResult()
            .getOrThrow()
        if (resultCode != Activity.RESULT_OK) {
            unregisterListener()
            markStoreUpdateAvailable(true)
        }
    }

    override fun startListening() {
        manager.registerListener(installStateListener)
    }

    override fun stopListening() {
        manager.unregisterListener(installStateListener)
    }

    override fun completeUpdateInStore() {
        manager.completeUpdate(flexibleUpdateOptions)
    }
}
