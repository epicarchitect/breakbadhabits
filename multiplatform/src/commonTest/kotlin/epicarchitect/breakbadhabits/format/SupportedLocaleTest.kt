package epicarchitect.breakbadhabits.format

import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.Month
import kotlin.test.Test
import kotlin.test.assertEquals

class SupportedLocaleTest {

    @Test
    fun supportedLanguagesStayUnchanged() {
        assertEquals(
            expected = "en",
            actual = supportedLocaleLanguage("en"),
        )
        assertEquals(
            expected = "ru",
            actual = supportedLocaleLanguage("ru"),
        )
    }

    @Test
    fun unsupportedLanguagesFallBackToEnglish() {
        assertEquals(
            expected = "en",
            actual = supportedLocaleLanguage("de"),
        )
        assertEquals(
            expected = "en",
            actual = supportedLocaleLanguage("vi"),
        )
        assertEquals(
            expected = "en",
            actual = supportedLocaleLanguage("ja"),
        )
        assertEquals(
            expected = "en",
            actual = supportedLocaleLanguage(null),
        )
    }

    @Test
    fun monthNamesUseStandaloneCapitalizedForm() {
        assertEquals(
            expected = "Декабрь",
            actual = monthName(
                month = Month.DECEMBER,
                language = "ru",
            ),
        )
        assertEquals(
            expected = "December",
            actual = monthName(
                month = Month.DECEMBER,
                language = "en",
            ),
        )
    }

    @Test
    fun weekdayNamesUseShortCapitalizedForm() {
        assertEquals(
            expected = "Пн",
            actual = weekdayName(
                dayOfWeek = DayOfWeek.MONDAY,
                language = "ru",
            ),
        )
        assertEquals(
            expected = "Вс",
            actual = weekdayName(
                dayOfWeek = DayOfWeek.SUNDAY,
                language = "ru",
            ),
        )
        assertEquals(
            expected = "Mon",
            actual = weekdayName(
                dayOfWeek = DayOfWeek.MONDAY,
                language = "en",
            ),
        )
    }
}
