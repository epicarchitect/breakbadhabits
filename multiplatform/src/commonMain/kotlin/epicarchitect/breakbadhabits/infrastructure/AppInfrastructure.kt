package epicarchitect.breakbadhabits.infrastructure

import androidx.navigation3.runtime.NavKey
import epicarchitect.breakbadhabits.analytics.AnalyticsOperator
import epicarchitect.breakbadhabits.appupdate.AppUpdateHandler
import epicarchitect.breakbadhabits.config.AppBuildConfig
import epicarchitect.breakbadhabits.database.AppDatabaseFactory
import epicarchitect.breakbadhabits.export.DataExporter
import epicarchitect.breakbadhabits.notifications.NotificationManager
import epicarchitect.breakbadhabits.premium.PremiumStore
import epicarchitect.breakbadhabits.review.ReviewPrompt
import epicarchitect.breakbadhabits.widget.AppWidgetManager
import io.ktor.client.HttpClient
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.channels.Channel
import kotlinx.serialization.json.Json

lateinit var AppDatabaseFactory: AppDatabaseFactory
lateinit var AnalyticsOperator: AnalyticsOperator
lateinit var PremiumStore: PremiumStore
lateinit var DataExporter: DataExporter
lateinit var ReviewPrompter: ReviewPrompt
lateinit var AppBuildConfig: AppBuildConfig
lateinit var AppUpdateHandler: AppUpdateHandler
lateinit var AppWidgetManager: AppWidgetManager
lateinit var NotificationManager: NotificationManager

val AppDatabase by lazy {
    AppDatabaseFactory.create(databaseName = "breakbadhabits.db")
}

val HttpClient = HttpClient {
    install(ContentNegotiation) {
        json(
            Json {
                ignoreUnknownKeys = true
            },
        )
    }
}

val DeepLinkChannel = Channel<NavKey>(Channel.BUFFERED)
