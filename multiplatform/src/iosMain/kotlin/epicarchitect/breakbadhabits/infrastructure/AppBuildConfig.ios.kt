package epicarchitect.breakbadhabits.infrastructure

import kotlin.experimental.ExperimentalNativeApi
import kotlin.native.Platform
import platform.Foundation.NSBundle

@OptIn(ExperimentalNativeApi::class)
actual object AppBuildConfig {
    actual val versionName: String
        get() = NSBundle.mainBundle
            .objectForInfoDictionaryKey("CFBundleShortVersionString") as? String ?: ""

    actual val versionCode: Int
        get() = build.toIntOrNull() ?: 0

    actual val isDebug: Boolean
        get() = Platform.isDebugBinary

    actual val platform: AppPlatform
        get() = AppPlatform.Ios

    private val build: String by lazy {
        NSBundle.mainBundle
            .objectForInfoDictionaryKey("CFBundleVersion") as? String ?: ""
    }
}
