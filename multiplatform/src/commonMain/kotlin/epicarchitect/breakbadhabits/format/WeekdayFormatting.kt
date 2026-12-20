package epicarchitect.breakbadhabits.format

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalLocale
import kotlinx.datetime.DayOfWeek

@Composable
fun DayOfWeek.formatted(): String {
    val language = supportedLocaleLanguage(LocalLocale.current.language)
    val dayOfWeek = this
    return remember(language, dayOfWeek) {
        weekdayName(dayOfWeek = dayOfWeek, language = language)
    }
}
