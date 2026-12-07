package epicarchitect.breakbadhabits.appupdate

import android.app.Activity
import androidx.activity.ComponentActivity
import androidx.lifecycle.Lifecycle
import com.google.android.play.core.appupdate.AppUpdateInfo
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.google.android.play.core.appupdate.AppUpdateOptions
import com.google.android.play.core.install.InstallStateUpdatedListener
import com.google.android.play.core.install.model.AppUpdateType
import com.google.android.play.core.install.model.InstallStatus
import com.google.android.play.core.install.model.UpdateAvailability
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
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

class AppUpdateHandlerImpl : AndroidAppUpdateHandler {
    private val coroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val manager = AppUpdateManagerFactory.create(application)
    private val storeUpdateAvailable = MutableStateFlow(false)

    // Product decision: when RuStore is installed, updates are routed through RuStore
    // even in the Google Play build, so Play in-app updates are intentionally ignored.
    override val updateAvailable = combine(
        RemoteConfigStore.state,
        storeUpdateAvailable,
    ) { config, storeUpdate ->
        if (application.isRuStoreInstalled()) {
            val versionCode = config?.ruStoreAppInfo?.versionCode
            versionCode != null && versionCode > AppBuildConfig.versionCode
        } else {
            storeUpdate
        }
    }.stateIn(
        scope = coroutineScope,
        started = SharingStarted.Eagerly,
        initialValue = false,
    )
    private var activity: ComponentActivity? = null
    private var updateStarted = false
    private var completionStarted = false

    private val installStateListener = InstallStateUpdatedListener { state ->
        when (state.installStatus()) {
            InstallStatus.DOWNLOADED -> {
                completeUpdate()
            }

            InstallStatus.FAILED, InstallStatus.CANCELED -> {
                unregisterListener()
                storeUpdateAvailable.value = true
            }

            else -> Unit
        }
    }

    override fun attach(activity: ComponentActivity) {
        this.activity = activity
    }

    override fun detach() {
        activity = null
    }

    override fun handle() {
        // RuStore takes precedence; Play update checks are skipped by the product decision above.
        if (application.isRuStoreInstalled()) {
            storeUpdateAvailable.value = false
            return
        }

        manager.appUpdateInfo.addOnSuccessListener { info ->
            when {
                info.installStatus() == InstallStatus.DOWNLOADED -> completeUpdate()

                info.installStatus() == InstallStatus.DOWNLOADING ||
                    info.installStatus() == InstallStatus.PENDING ||
                    info.installStatus() == InstallStatus.INSTALLING ||
                    info.updateAvailability() ==
                    UpdateAvailability.DEVELOPER_TRIGGERED_UPDATE_IN_PROGRESS -> {
                    storeUpdateAvailable.value = false
                    registerListener()
                }

                info.updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE &&
                    info.isUpdateTypeAllowed(AppUpdateType.FLEXIBLE) &&
                    !updateStarted -> {
                    storeUpdateAvailable.value = true
                }

                else -> {
                    storeUpdateAvailable.value = false
                }
            }
        }.addOnFailureListener {
            storeUpdateAvailable.value = false
        }
    }

    override fun requestUpdate() {
        when {
            application.isRuStoreInstalled() -> openUrl(RuStoreAppUrl)

            updateStarted || !storeUpdateAvailable.value -> Unit

            else -> activity?.let { host ->
                storeUpdateAvailable.value = false
                manager.appUpdateInfo.addOnSuccessListener { info ->
                    if (info.updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE &&
                        info.isUpdateTypeAllowed(AppUpdateType.FLEXIBLE)
                    ) {
                        startUpdate(info = info, host = host)
                    }
                }.addOnFailureListener {
                    storeUpdateAvailable.value = true
                }
            }
        }
    }

    private fun startUpdate(
        info: AppUpdateInfo,
        host: ComponentActivity,
    ) {
        if (!host.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) return

        storeUpdateAvailable.value = false
        registerListener()
        manager.startUpdateFlow(
            info,
            host,
            AppUpdateOptions.newBuilder(AppUpdateType.FLEXIBLE).build(),
        ).addOnSuccessListener { resultCode ->
            if (resultCode != Activity.RESULT_OK) {
                unregisterListener()
                storeUpdateAvailable.value = true
            }
        }.addOnFailureListener {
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
        manager.completeUpdate()
    }
}
