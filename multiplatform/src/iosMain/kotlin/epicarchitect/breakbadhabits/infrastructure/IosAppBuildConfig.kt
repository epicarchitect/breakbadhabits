package epicarchitect.breakbadhabits.infrastructure

import epicarchitect.breakbadhabits.config.AppBuildConfig
import platform.Foundation.NSBundle
import kotlin.experimental.ExperimentalNativeApi

@OptIn(ExperimentalNativeApi::class)
class IosAppBuildConfig : AppBuildConfig {
    override val platform
        get() = AppPlatform.Ios

    override val isDebug: Boolean
        get() = Platform.isDebugBinary

    override val versionName: String
        get() = NSBundle.mainBundle.objectForInfoDictionaryKey("CFBundleShortVersionString") as? String ?: ""

    override val versionCode: Int
        get() = (NSBundle.mainBundle.objectForInfoDictionaryKey("CFBundleVersion") as? String ?: "").toIntOrNull() ?: 0

    override val targetStore: TargetStore
        get() = TargetStore.AppleStore
}
