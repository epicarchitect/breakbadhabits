package epicarchitect.breakbadhabits.format

import android.text.format.DateFormat
import epicarchitect.breakbadhabits.infrastructure.Application
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.Month
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.number
import kotlinx.datetime.toJavaLocalDate
import kotlinx.datetime.toJavaLocalDateTime
import kotlinx.datetime.toJavaLocalTime
import java.time.chrono.IsoChronology
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeFormatterBuilder
import java.time.format.FormatStyle
import java.time.format.TextStyle
import java.util.Locale
import java.time.DayOfWeek as JavaDayOfWeek
import java.time.Month as JavaMonth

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

actual fun LocalDateTime.formatted(): String {
    val locale = currentLocale()
    val use24Hour = is24HourFormat()
    val pattern = try {
        DateFormat.getBestDateTimePattern(
            locale,
            if (use24Hour) "yMMMMdHm" else "yMMMMdhm",
        )
    } catch (_: Exception) {
        DateTimeFormatterBuilder.getLocalizedDateTimePattern(
            FormatStyle.LONG,
            FormatStyle.SHORT,
            IsoChronology.INSTANCE,
            locale,
        )
    }
    return DateTimeFormatter.ofPattern(pattern, locale).format(toJavaLocalDateTime())
}

private fun currentLocale(): Locale {
    val locale = try {
        Application.resources.configuration.locales[0]
    } catch (_: Exception) {
        Locale.getDefault()
    }
    return Locale.forLanguageTag(supportedLocaleLanguage(locale.language))
}

actual fun is24HourFormat(): Boolean = try {
    DateFormat.is24HourFormat(Application)
} catch (_: Exception) {
    true
}

actual fun monthName(
    month: Month,
    language: String,
): String {
    val locale = Locale.forLanguageTag(language)
    return JavaMonth.of(month.number)
        .getDisplayName(TextStyle.FULL_STANDALONE, locale)
        .replaceFirstChar { it.uppercaseChar() }
}

actual fun weekdayName(
    dayOfWeek: DayOfWeek,
    language: String,
): String {
    val locale = Locale.forLanguageTag(language)
    return JavaDayOfWeek.of(dayOfWeek.isoDayNumber)
        .getDisplayName(TextStyle.SHORT, locale)
        .replaceFirstChar { it.uppercaseChar() }
}
