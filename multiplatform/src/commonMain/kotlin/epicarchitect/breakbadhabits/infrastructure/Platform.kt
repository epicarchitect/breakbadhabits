package epicarchitect.breakbadhabits.infrastructure

enum class Platform {
    Android,
    Ios
}

expect val AppPlatform: Platform
