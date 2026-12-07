package epicarchitect.breakbadhabits.screens.premium

import androidx.compose.runtime.Composable
import epicarchitect.breakbadhabits.format.formatted
import epicarchitect.breakbadhabits.infrastructure.AppTimeZone
import epicarchitect.breakbadhabits.premium.PremiumProduct
import epicarchitect.breakbadhabits.premium.PremiumProductId
import epicarchitect.breakbadhabits.premium.PremiumPromotion
import epicarchitect.breakbadhabits.resources.Res
import epicarchitect.breakbadhabits.resources.paywall_intro_offer
import epicarchitect.breakbadhabits.resources.paywall_offer_lifetime
import epicarchitect.breakbadhabits.resources.paywall_offer_month
import epicarchitect.breakbadhabits.resources.paywall_offer_year
import epicarchitect.breakbadhabits.resources.paywall_plan_unit_month
import epicarchitect.breakbadhabits.resources.paywall_plan_unit_year
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Instant

internal data class PaywallTariffOption(
    val id: PremiumProductId,
    val product: PremiumProduct?,
    val note: String?,
    val discountPercent: Int?,
    val savingsAmount: String?,
)

internal data class PaywallTariffPrice(
    val priceLabel: String,
    val basePriceLabel: String?,
    val unit: String?,
    val savingsAmount: String?,
    val promotionUntil: String?,
)

internal fun PremiumProduct?.activePromotion(now: Instant): PremiumPromotion? =
    this?.promotion?.takeIf { it.endDate == null || it.endDate > now }

internal fun PremiumPromotion.endDateLabel(): String? = endDate
    ?.toLocalDateTime(AppTimeZone)
    ?.date
    ?.formatted()

internal fun PaywallTariffOption.displayNote(introNote: String?): String? =
    if (product?.trialDays == null && introNote != null) introNote else note

@Composable
internal fun PaywallTariffOption.unitLabel(): String? = when (id) {
    PremiumProductId.Month -> stringResource(Res.string.paywall_plan_unit_month)
    PremiumProductId.Year -> stringResource(Res.string.paywall_plan_unit_year)
    PremiumProductId.Lifetime -> null
}

@Composable
internal fun PaywallTariffOption.introNote(unit: String): String? =
    product?.introOffer?.let { (priceLabel, nextPriceLabel) ->
        stringResource(Res.string.paywall_intro_offer, priceLabel, nextPriceLabel, unit)
    }

internal fun PremiumProductId.titleResource() = when (this) {
    PremiumProductId.Lifetime -> Res.string.paywall_offer_lifetime
    PremiumProductId.Month -> Res.string.paywall_offer_month
    PremiumProductId.Year -> Res.string.paywall_offer_year
}
