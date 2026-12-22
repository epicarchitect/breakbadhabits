package epicarchitect.breakbadhabits.appupdate

import androidx.activity.ComponentActivity
import epicarchitect.breakbadhabits.infrastructure.AppBuildConfig
import epicarchitect.breakbadhabits.infrastructure.Application
import epicarchitect.breakbadhabits.remoteconfig.RemoteConfigStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

abstract class AppUpdateHandlerBase : AndroidAppUpdateHandler {
    protected val coroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val storeUpdateAvailable = MutableStateFlow(false)

    protected open val ignoreStoreUpdateWhenRuStoreInstalled: Boolean
        get() = false

    // Product decision: when RuStore is installed, updates are routed through RuStore
    // even in the Google Play build, so Play in-app updates are intentionally ignored.
    override val updateAvailable: StateFlow<Boolean> = combine(
        RemoteConfigStore.state,
        storeUpdateAvailable,
    ) { config, storeUpdate ->
        val configVersion = config?.ruStoreAppInfo?.versionCode
        if (Application.isRuStoreInstalled()) {
            if (ignoreStoreUpdateWhenRuStoreInstalled) {
                configVersion != null && configVersion > AppBuildConfig.versionCode
            } else {
                storeUpdate ||
                    (configVersion != null && configVersion > AppBuildConfig.versionCode)
            }
        } else {
            storeUpdate
        }
    }.stateIn(
        scope = coroutineScope,
        started = SharingStarted.Eagerly,
        initialValue = false,
    )
    protected var activity: ComponentActivity? = null
    private var updateStarted = false
    private var completionStarted = false

    override fun attach(activity: ComponentActivity) {
        this.activity = activity
    }

    override fun detach() {
        activity = null
    }

    protected fun markStoreUpdateAvailable(available: Boolean) {
        storeUpdateAvailable.value = available
    }

    protected fun isStoreUpdateAvailable(): Boolean = storeUpdateAvailable.value

    protected fun canStartUpdate(): Boolean = !updateStarted

    protected fun registerListener() {
        if (updateStarted) return
        startListening()
        updateStarted = true
    }

    protected fun unregisterListener() {
        if (!updateStarted) return
        stopListening()
        updateStarted = false
    }

    protected fun completeUpdate() {
        if (completionStarted) return
        completionStarted = true
        storeUpdateAvailable.value = false
        unregisterListener()
        completeUpdateInStore()
    }

    protected abstract fun startListening()

    protected abstract fun stopListening()

    protected abstract fun completeUpdateInStore()
}
