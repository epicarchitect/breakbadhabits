package epicarchitect.breakbadhabits.format

import android.text.format.DateFormat
import epicarchitect.breakbadhabits.infrastructure.Application
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.toJavaLocalDate
import kotlinx.datetime.toJavaLocalTime
import java.time.chrono.IsoChronology
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeFormatterBuilder
import java.time.format.FormatStyle
import java.util.Locale

actual fun LocalDate.formatted(): String {
    val locale = currentLocale()
    val pattern = try {
        DateFormat.getBestDateTimePattern(locale, "yMMMMd")
    } catch (_: Exception) {
        DateTimeFormatterBuilder.getLocalizedDateTimePattern(
            FormatStyle.LONG,
            null,
            IsoChronology.INSTANCE,
            locale,
        )
    }
    return DateTimeFormatter.ofPattern(pattern, locale).format(toJavaLocalDate())
}

actual fun LocalTime.formatted(): String {
    val locale = currentLocale()
    val use24Hour = is24HourFormat()
    val pattern = try {
        DateFormat.getBestDateTimePattern(locale, if (use24Hour) "Hm" else "hm")
    } catch (_: Exception) {
        if (use24Hour) "HH:mm" else "h:mm a"
    }
    return DateTimeFormatter.ofPattern(pattern, locale).format(toJavaLocalTime())
}

private fun currentLocale() = try {
    Application.resources.configuration.locales[0]
} catch (_: Exception) {
    Locale.getDefault()
}

actual fun is24HourFormat(): Boolean = try {
    DateFormat.is24HourFormat(Application)
} catch (_: Exception) {
    true
}
