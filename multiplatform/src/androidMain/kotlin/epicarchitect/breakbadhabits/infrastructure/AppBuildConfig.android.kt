package epicarchitect.breakbadhabits.infrastructure

import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo

actual object AppBuildConfig {
    actual val versionName: String
        get() = packageInfo.versionName.orEmpty()

    actual val versionCode: Int
        get() = packageInfo.longVersionCode.toInt()

    actual val isDebug: Boolean
        get() = (Application.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0

    actual val platform: AppPlatform
        get() = AppPlatform.Android

    @Suppress("DEPRECATION")
    private val packageInfo: PackageInfo by lazy {
        Application.packageManager.getPackageInfo(Application.packageName, 0)
    }
}
