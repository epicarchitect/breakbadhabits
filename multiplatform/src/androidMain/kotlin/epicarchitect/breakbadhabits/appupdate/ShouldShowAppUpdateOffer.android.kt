package epicarchitect.breakbadhabits.appupdate

import android.content.pm.PackageManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import epicarchitect.breakbadhabits.infrastructure.AppBuildConfig
import epicarchitect.breakbadhabits.infrastructure.Application
import epicarchitect.breakbadhabits.remoteconfig.RemoteConfigStore

private const val RUSTORE_PACKAGE = "ru.vk.store"

@Composable
actual fun rememberShouldShowAppUpdateOffer(): Boolean {
    val config = RemoteConfigStore.state.collectAsState().value
    val configVersionCode = config?.ruStoreAppInfo?.versionCode

    return remember(configVersionCode) {
        val versionCode = configVersionCode ?: return@remember false
        if (versionCode <= AppBuildConfig.versionCode) return@remember false

        try {
            Application.packageManager.getPackageInfo(RUSTORE_PACKAGE, 0)
            true
        } catch (_: PackageManager.NameNotFoundException) {
            false
        }
    }
}
