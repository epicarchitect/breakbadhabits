package epicarchitect.breakbadhabits.format

import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.Month

expect fun LocalDate.formatted(): String

expect fun LocalTime.formatted(): String

expect fun LocalDateTime.formatted(): String

expect fun is24HourFormat(): Boolean

expect fun monthName(
    month: Month,
    language: String,
): String

expect fun weekdayName(
    dayOfWeek: DayOfWeek,
    language: String,
): String

internal fun supportedLocaleLanguage(language: String?): String = when (language) {
    "en", "ru" -> language
    else -> "en"
}

fun ClosedRange<LocalDateTime>.formatted() = when {
    start == endInclusive -> start.formatted()

    start.date == endInclusive.date -> {
        start.formatted() + " — " + endInclusive.time.formatted()
    }

    else -> start.formatted() + " — " + endInclusive.formatted()
}
