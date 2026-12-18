package epicarchitect.breakbadhabits.infrastructure

import android.app.Application
import android.content.pm.ApplicationInfo
import epicarchitect.breakbadhabits.config.AppBuildConfig

class AndroidAppBuildConfig(
    private val application: Application,
    override val targetStore: TargetStore,
) : AppBuildConfig {
    private val packageInfo by lazy {
        application.packageManager.getPackageInfo(application.packageName, 0)
    }

    override val platform
        get() = AppPlatform.Android

    override val isDebug: Boolean
        get() = (application.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0

    override val versionName: String
        get() = packageInfo.versionName.orEmpty()

    override val versionCode: Int
        get() = packageInfo.longVersionCode.toInt()
}
