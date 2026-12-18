package epicarchitect.breakbadhabits.screens.premium

import androidx.compose.runtime.Composable
import epicarchitect.breakbadhabits.format.formatted
import epicarchitect.breakbadhabits.premium.ProductId
import epicarchitect.breakbadhabits.premium.Promotion
import epicarchitect.breakbadhabits.premium.StoreProduct
import epicarchitect.breakbadhabits.resources.Res
import epicarchitect.breakbadhabits.resources.paywall_analytics_per_year
import epicarchitect.breakbadhabits.resources.paywall_intro_offer
import epicarchitect.breakbadhabits.resources.paywall_offer_lifetime
import epicarchitect.breakbadhabits.resources.paywall_offer_month
import epicarchitect.breakbadhabits.resources.paywall_offer_year
import epicarchitect.breakbadhabits.resources.paywall_per_month
import epicarchitect.breakbadhabits.resources.paywall_plan_unit_month
import epicarchitect.breakbadhabits.resources.paywall_plan_unit_year
import epicarchitect.breakbadhabits.resources.paywall_tariff_lifetime_note
import epicarchitect.breakbadhabits.resources.paywall_tariff_month_note
import epicarchitect.breakbadhabits.resources.paywall_trial_badge
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Instant

// RuStore promotions start at 00:00 and end at 23:59:59 Moscow time:
// https://www.rustore.ru/help/developers/monetization/promotions-payment-sheet
private val PromotionTimeZone = TimeZone.of("Europe/Moscow")

internal fun StoreProduct?.activePromotion(now: Instant): Promotion? =
    this?.promotion?.takeIf { it.endDate == null || it.endDate > now }

internal fun Promotion.promotionEndDate(): LocalDate? = endDate
    ?.toLocalDateTime(PromotionTimeZone)
    ?.date

internal fun Promotion.endDateLabel(): String? = promotionEndDate()?.formatted()

@Composable
internal fun StoreProduct.unitLabel(): String? = when (id) {
    ProductId.Month -> stringResource(Res.string.paywall_plan_unit_month)
    ProductId.Year -> stringResource(Res.string.paywall_plan_unit_year)
    ProductId.Lifetime -> null
}

@Composable
internal fun StoreProduct.tariffNote(introNote: String?): String {
    val subscription = this as? StoreProduct.Subscription
    val note = when (id) {
        ProductId.Month -> subscription?.trialDays?.let { trialDays ->
            pluralStringResource(Res.plurals.paywall_trial_badge, trialDays, trialDays)
        } ?: stringResource(Res.string.paywall_tariff_month_note)

        ProductId.Year -> subscription?.monthlyPriceLabel?.let { monthlyLabel ->
            stringResource(Res.string.paywall_per_month, monthlyLabel)
        } ?: stringResource(Res.string.paywall_analytics_per_year)

        ProductId.Lifetime -> stringResource(Res.string.paywall_tariff_lifetime_note)
    }

    return if (subscription?.trialDays == null && introNote != null) introNote else note
}

@Composable
internal fun StoreProduct?.introNote(unit: String): String? =
    (this as? StoreProduct.Subscription)?.introOffer?.let { (priceLabel, nextPriceLabel) ->
        stringResource(Res.string.paywall_intro_offer, priceLabel, nextPriceLabel, unit)
    }

internal fun ProductId.titleResource() = when (this) {
    ProductId.Lifetime -> Res.string.paywall_offer_lifetime
    ProductId.Month -> Res.string.paywall_offer_month
    ProductId.Year -> Res.string.paywall_offer_year
}
