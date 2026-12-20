@file:Suppress("MagicNumber")

package epicarchitect.breakbadhabits.format

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import epicarchitect.breakbadhabits.datetime.MonthOfYear
import epicarchitect.breakbadhabits.uikit.PreviewTheme
import kotlinx.datetime.Month

@Composable
fun MonthOfYear.formatted(): String {
    val language = supportedLocaleLanguage(LocalLocale.current.language)
    return remember(language, month, year) {
        "${monthName(month = month, language = language)} $year"
    }
}

@Preview(locale = "en")
@Preview(locale = "ru")
@Composable
private fun MonthOfYearPreview() {
    PreviewTheme {
        Text(
            modifier = Modifier.padding(16.dp),
            text = MonthOfYear(year = 2026, month = Month.NOVEMBER).formatted(),
        )
    }
}
