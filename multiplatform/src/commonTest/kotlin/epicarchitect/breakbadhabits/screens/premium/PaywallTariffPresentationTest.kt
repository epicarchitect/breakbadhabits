package epicarchitect.breakbadhabits.screens.premium

import epicarchitect.breakbadhabits.premium.Promotion
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

class PaywallTariffPresentationTest {

    @Test
    fun promotionEndDateUsesMoscowCalendarDate() {
        val promotion = Promotion(
            basePriceLabel = "990 ₽",
            percent = 50,
            endDate = Instant.parse("2027-01-11T20:59:59Z"),
        )

        assertEquals(
            expected = LocalDate(2027, 1, 11),
            actual = promotion.promotionEndDate(),
        )
    }
}
