package epicarchitect.breakbadhabits.infrastructure

expect object AppBuildConfig {
    val versionName: String
    val versionCode: Int
    val isDebug: Boolean
    val platform: AppPlatform
}
