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
import epicarchitect.breakbadhabits.infrastructure.AnalyticsOperator
import epicarchitect.breakbadhabits.infrastructure.Application
import epicarchitect.breakbadhabits.url.RuStoreAppUrl
import epicarchitect.breakbadhabits.url.openUrl

class AppUpdateHandlerImpl : AppUpdateHandlerBase() {
    override val ignoreStoreUpdateWhenRuStoreInstalled = true
    private val manager = AppUpdateManagerFactory.create(Application)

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

    override fun handle() {
        // RuStore takes precedence; Play update checks are skipped by the product decision.
        if (Application.isRuStoreInstalled()) {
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
        }.addOnFailureListener { exception ->
            AnalyticsOperator.logError(exception)
            storeUpdateAvailable.value = false
        }
    }

    override fun requestUpdate() {
        when {
            Application.isRuStoreInstalled() -> openUrl(RuStoreAppUrl)

            updateStarted || !storeUpdateAvailable.value -> Unit

            else -> activity?.let { host ->
                storeUpdateAvailable.value = false
                manager.appUpdateInfo.addOnSuccessListener { info ->
                    if (info.updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE &&
                        info.isUpdateTypeAllowed(AppUpdateType.FLEXIBLE)
                    ) {
                        startUpdate(info = info, host = host)
                    }
                }.addOnFailureListener { exception ->
                    AnalyticsOperator.logError(exception)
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
        }.addOnFailureListener { exception ->
            AnalyticsOperator.logError(exception)
            unregisterListener()
            storeUpdateAvailable.value = true
        }
    }

    override fun startListening() {
        manager.registerListener(installStateListener)
    }

    override fun stopListening() {
        manager.unregisterListener(installStateListener)
    }

    override fun completeUpdateInStore() {
        manager.completeUpdate()
    }
}
