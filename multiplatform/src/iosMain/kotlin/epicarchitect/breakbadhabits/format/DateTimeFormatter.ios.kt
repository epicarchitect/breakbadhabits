package epicarchitect.breakbadhabits.format

import epicarchitect.breakbadhabits.infrastructure.AppTimeZone
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.Month
import kotlinx.datetime.TransitionHandler
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.toInstant
import platform.Foundation.NSDate
import platform.Foundation.NSDateFormatter
import platform.Foundation.NSDateFormatterLongStyle
import platform.Foundation.NSDateFormatterShortStyle
import platform.Foundation.NSLocale
import platform.Foundation.currentLocale
import platform.Foundation.languageCode

actual fun LocalDate.formatted(): String {
    val seconds = atStartOfDayIn(AppTimeZone)
        .toEpochMilliseconds() / 1000.0
    val formatter = NSDateFormatter().apply {
        locale = currentLocale()
        dateStyle = NSDateFormatterLongStyle
    }
    return formatter.stringFromDate(
        NSDate(timeIntervalSinceReferenceDate = seconds - 978307200.0),
    )
}

actual fun LocalTime.formatted(): String {
    val dateTime = LocalDateTime(
        date = LocalDate(year = 2000, month = 1, day = 1),
        time = this,
    )
    val seconds = dateTime
        .toInstant(
            timeZone = AppTimeZone,
            onTransition = TransitionHandler.USE_OFFSET_BEFORE,
        )
        .toEpochMilliseconds() / 1000.0
    val formatter = NSDateFormatter().apply {
        locale = currentLocale()
        timeStyle = NSDateFormatterShortStyle
    }
    return formatter.stringFromDate(
        NSDate(timeIntervalSinceReferenceDate = seconds - 978307200.0),
    )
}

actual fun LocalDateTime.formatted(): String {
    val seconds = toInstant(
        timeZone = AppTimeZone,
        onTransition = TransitionHandler.USE_OFFSET_BEFORE,
    ).toEpochMilliseconds() / 1000.0
    val formatter = NSDateFormatter().apply {
        locale = currentLocale()
        dateStyle = NSDateFormatterLongStyle
        timeStyle = NSDateFormatterShortStyle
    }
    return formatter.stringFromDate(
        NSDate(timeIntervalSinceReferenceDate = seconds - 978307200.0),
    )
}

actual fun is24HourFormat(): Boolean {
    val hourFormat = NSDateFormatter.dateFormatFromTemplate(
        tmplate = "j",
        options = 0UL,
        locale = NSLocale.currentLocale,
    )
    return hourFormat == null || 'a' !in hourFormat
}

actual fun monthName(
    month: Month,
    language: String,
): String {
    val formatter = NSDateFormatter().apply {
        locale = NSLocale(localeIdentifier = language)
    }
    return (formatter.standaloneMonthSymbols[month.ordinal] as String)
        .replaceFirstChar { it.uppercaseChar() }
}

actual fun weekdayName(
    dayOfWeek: DayOfWeek,
    language: String,
): String {
    val formatter = NSDateFormatter().apply {
        locale = NSLocale(localeIdentifier = language)
    }
    val index = (dayOfWeek.ordinal + 1) % 7
    return (formatter.shortWeekdaySymbols[index] as String)
        .replaceFirstChar { it.uppercaseChar() }
}

private fun currentLocale(): NSLocale {
    val language = supportedLocaleLanguage(NSLocale.currentLocale.languageCode)
    val hourCycle = if (is24HourFormat()) "h23" else "h12"
    return NSLocale(localeIdentifier = "$language-u-hc-$hourCycle")
}
