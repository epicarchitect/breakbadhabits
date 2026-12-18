package epicarchitect.breakbadhabits.infrastructure

import android.content.pm.ApplicationInfo

actual object AppBuildConfig {
    private val packageInfo by lazy {
        Application.packageManager.getPackageInfo(Application.packageName, 0)
    }

    private val applicationInfo by lazy {
        Application.applicationInfo
    }

    actual val platform
        get() = AppPlatform.Android

    actual val isDebug: Boolean
        get() = (applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0

    actual val versionName: String
        get() = packageInfo.versionName.orEmpty()

    actual val versionCode: Int
        get() = packageInfo.longVersionCode.toInt()

    actual val targetStore: TargetStore
        get() = when (val store = applicationInfo.metaData?.getString("target_store")) {
            "googleplay" -> TargetStore.GooglePlay
            "rustore" -> TargetStore.RuStore
            else -> error("Unknown target store: $store")
        }
}
