package epicarchitect.breakbadhabits.appupdate

import android.app.Activity
import androidx.activity.ComponentActivity
import epicarchitect.breakbadhabits.infrastructure.AppBuildConfig
import epicarchitect.breakbadhabits.infrastructure.application
import epicarchitect.breakbadhabits.remoteconfig.RemoteConfigStore
import epicarchitect.breakbadhabits.url.RuStoreAppUrl
import epicarchitect.breakbadhabits.url.openUrl
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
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

class AppUpdateHandlerImpl : AndroidAppUpdateHandler {
    private val coroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val manager = RuStoreAppUpdateManagerFactory.create(application)
    private val flexibleUpdateOptions = AppUpdateOptions.Builder()
        .appUpdateType(AppUpdateType.FLEXIBLE)
        .build()
    private val storeUpdateAvailable = MutableStateFlow(false)
    override val updateAvailable: StateFlow<Boolean> = combine(
        RemoteConfigStore.state,
        storeUpdateAvailable,
    ) { config, storeUpdate ->
        val versionCode = config?.ruStoreAppInfo?.versionCode
        storeUpdate ||
            (
                application.isRuStoreInstalled() &&
                    versionCode != null &&
                    versionCode > AppBuildConfig.versionCode
                )
    }.stateIn(
        scope = coroutineScope,
        started = SharingStarted.Eagerly,
        initialValue = false,
    )
    private var updateStarted = false
    private var completionStarted = false

    private val installStateListener = InstallStateUpdateListener { state ->
        when (state.installStatus) {
            InstallStatus.DOWNLOADED -> {
                completeUpdate()
            }

            InstallStatus.FAILED, InstallStatus.DOWNLOAD_INTERRUPTED -> {
                unregisterListener()
                storeUpdateAvailable.value = true
            }

            else -> Unit
        }
    }

    override fun attach(activity: ComponentActivity) = Unit

    override fun detach() = Unit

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
                        storeUpdateAvailable.value = false
                        registerListener()
                    }

                    info.updateAvailability == UpdateAvailability.UPDATE_AVAILABLE &&
                        info.isUpdateTypeAllowed(AppUpdateType.FLEXIBLE) &&
                        !updateStarted -> {
                        storeUpdateAvailable.value = true
                    }

                    else -> {
                        storeUpdateAvailable.value = false
                    }
                }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                storeUpdateAvailable.value = false
            }
        }
    }

    override fun requestUpdate() {
        if (updateStarted) return
        if (!storeUpdateAvailable.value) {
            openUrl(RuStoreAppUrl)
            return
        }

        storeUpdateAvailable.value = false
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
            } catch (_: Exception) {
                unregisterListener()
                storeUpdateAvailable.value = true
            }
        }
    }

    private suspend fun startUpdate(info: AppUpdateInfo) {
        storeUpdateAvailable.value = false
        registerListener()
        val resultCode = manager
            .startUpdateFlow(appUpdateInfo = info, appUpdateOptions = flexibleUpdateOptions)
            .toSuspendResult()
            .getOrThrow()
        if (resultCode != Activity.RESULT_OK) {
            unregisterListener()
            storeUpdateAvailable.value = true
        }
    }

    private fun registerListener() {
        if (updateStarted) return
        manager.registerListener(installStateListener)
        updateStarted = true
    }

    private fun unregisterListener() {
        if (!updateStarted) return
        manager.unregisterListener(installStateListener)
        updateStarted = false
    }

    private fun completeUpdate() {
        if (completionStarted) return
        completionStarted = true
        storeUpdateAvailable.value = false
        unregisterListener()
        manager.completeUpdate(flexibleUpdateOptions)
    }
}
