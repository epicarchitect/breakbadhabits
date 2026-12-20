package epicarchitect.breakbadhabits.format

import epicarchitect.breakbadhabits.infrastructure.AppTimeZone
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TransitionHandler
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.toInstant
import platform.Foundation.NSDate
import platform.Foundation.NSDateFormatter
import platform.Foundation.NSDateFormatterLongStyle
import platform.Foundation.NSDateFormatterShortStyle
import platform.Foundation.NSLocale
import platform.Foundation.currentLocale

actual fun LocalDate.formatted(): String {
    val seconds = atStartOfDayIn(AppTimeZone)
        .toEpochMilliseconds() / 1000.0
    val formatter = NSDateFormatter().apply {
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
        timeStyle = NSDateFormatterShortStyle
    }
    return formatter.stringFromDate(
        NSDate(timeIntervalSinceReferenceDate = seconds - 978307200.0),
    )
}

actual fun is24HourFormat(): Boolean = hourFormatUses24Hour(
    NSDateFormatter.dateFormatFromTemplate(
        tmplate = "j",
        options = 0UL,
        locale = NSLocale.currentLocale,
    ),
)
