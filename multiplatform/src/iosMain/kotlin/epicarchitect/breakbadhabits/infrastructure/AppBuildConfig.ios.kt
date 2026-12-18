package epicarchitect.breakbadhabits.infrastructure

import platform.Foundation.NSBundle
import kotlin.experimental.ExperimentalNativeApi

@OptIn(ExperimentalNativeApi::class)
actual object AppBuildConfig {
    actual val platform: AppPlatform
        get() = AppPlatform.Ios

    actual val isDebug: Boolean
        get() = Platform.isDebugBinary

    actual val versionName: String
        get() = NSBundle.mainBundle.objectForInfoDictionaryKey("CFBundleShortVersionString") as? String ?: ""

    actual val versionCode: Int
        get() = (NSBundle.mainBundle.objectForInfoDictionaryKey("CFBundleVersion") as? String ?: "").toIntOrNull() ?: 0

    actual val targetStore: TargetStore
        get() = TargetStore.AppleStore
}
