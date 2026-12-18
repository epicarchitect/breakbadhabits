package epicarchitect.breakbadhabits.infrastructure

expect object AppBuildConfig {
    val platform: AppPlatform
    val isDebug: Boolean
    val versionName: String
    val versionCode: Int
    val targetStore: TargetStore
}
