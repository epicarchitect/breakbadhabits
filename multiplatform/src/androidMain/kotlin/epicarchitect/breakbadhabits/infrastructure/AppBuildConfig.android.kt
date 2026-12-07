package epicarchitect.breakbadhabits.infrastructure

import android.content.pm.ApplicationInfo

actual object AppBuildConfig {
    actual val versionName: String
        get() = packageInfo.versionName.orEmpty()

    actual val versionCode: Int
        get() = packageInfo.longVersionCode.toInt()

    actual val isDebug: Boolean
        get() = (application.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0

    actual val platform: AppPlatform
        get() = AppPlatform.Android

    @Suppress("DEPRECATION")
    private val packageInfo by lazy {
        application.packageManager.getPackageInfo(application.packageName, 0)
    }
}
