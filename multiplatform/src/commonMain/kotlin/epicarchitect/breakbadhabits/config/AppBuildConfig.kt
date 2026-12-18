package epicarchitect.breakbadhabits.config

import epicarchitect.breakbadhabits.infrastructure.AppPlatform
import epicarchitect.breakbadhabits.infrastructure.TargetStore

interface AppBuildConfig {
    val platform: AppPlatform
    val isDebug: Boolean
    val versionName: String
    val versionCode: Int
    val targetStore: TargetStore
}
