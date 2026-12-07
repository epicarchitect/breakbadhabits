package epicarchitect.breakbadhabits.review

import android.content.Context
import androidx.core.content.edit
import epicarchitect.breakbadhabits.infrastructure.AppDatabase
import epicarchitect.breakbadhabits.infrastructure.application
import epicarchitect.breakbadhabits.utils.installTime
import kotlinx.coroutines.flow.first
import kotlin.time.Clock
import kotlin.time.Instant

object ReviewPromptState {
    private val preferences = application.getSharedPreferences(
        "review_prompt",
        Context.MODE_PRIVATE,
    )

    suspend fun canRequest(): Boolean = canRequestReview(
        now = Clock.System.now(),
        installTime = application.installTime() ?: return false,
        lastRequestTime = preferences.getLong(LastRequestTimeKey, 0L)
            .takeIf { it > 0L }
            ?.let(Instant::fromEpochMilliseconds),
        habits = AppDatabase.habitsDao.habitsWithLastEvent().first(),
        eventRecordsCount = AppDatabase.habitEventRecordsDao.count(),
    )

    fun markRequested() {
        preferences.edit {
            putLong(LastRequestTimeKey, Clock.System.now().toEpochMilliseconds())
        }
    }
}

private const val LastRequestTimeKey = "last_request_time"
