package epicarchitect.breakbadhabits.infrastructure

import androidx.navigation3.runtime.NavKey
import epicarchitect.breakbadhabits.analytics.AnalyticsOperator
import epicarchitect.breakbadhabits.appupdate.AppUpdateHandler
import epicarchitect.breakbadhabits.database.AppDatabaseFactory
import epicarchitect.breakbadhabits.export.DataExporter
import epicarchitect.breakbadhabits.premium.PremiumStore
import epicarchitect.breakbadhabits.review.ReviewPrompt
import io.ktor.client.HttpClient
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.channels.Channel
import kotlinx.serialization.json.Json

lateinit var appDatabaseFactory: AppDatabaseFactory
lateinit var analyticsOperator: AnalyticsOperator
lateinit var premiumStore: PremiumStore
lateinit var dataExporter: DataExporter
lateinit var reviewPrompter: ReviewPrompt
lateinit var appUpdateHandler: AppUpdateHandler

val AppDatabase by lazy {
    appDatabaseFactory.create(databaseName = "breakbadhabits.db")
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
