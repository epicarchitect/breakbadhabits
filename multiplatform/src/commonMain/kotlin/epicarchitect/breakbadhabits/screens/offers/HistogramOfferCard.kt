package epicarchitect.breakbadhabits.screens.offers

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import epicarchitect.breakbadhabits.resources.Res
import epicarchitect.breakbadhabits.resources.abstinence_chart_premium_description
import epicarchitect.breakbadhabits.resources.abstinence_chart_title
import epicarchitect.breakbadhabits.resources.premium_offer_action
import epicarchitect.breakbadhabits.uikit.HistogramContent
import epicarchitect.breakbadhabits.uikit.PreviewTheme
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Duration.Companion.hours

const val PremiumOfferHistogramKey = "histogram"

private val HistogramOfferValues = listOf(3, 8, 5, 10, 7, 4, 9, 12, 6)
    .map { it.hours.inWholeSeconds.toFloat() }

@Composable
fun rememberHistogramCanBeShown(): Boolean? = rememberPremiumOfferCanBeShown(PremiumOfferHistogramKey)

@Composable
fun HistogramOfferCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    PremiumOfferCard(
        title = stringResource(Res.string.abstinence_chart_title),
        description = stringResource(Res.string.abstinence_chart_premium_description),
        actionText = stringResource(Res.string.premium_offer_action),
        onClick = onClick,
        onDismiss = rememberOfferDismissal(PremiumOfferHistogramKey),
        modifier = modifier,
    ) {
        Spacer(Modifier.height(12.dp))
        PremiumOfferSampleFrame(
            modifier = Modifier.padding(horizontal = 18.dp),
        ) {
            HistogramContent(
                modifier = Modifier.padding(vertical = 12.dp),
                values = HistogramOfferValues,
                chartHeight = 140.dp,
                summaryContainerColor = Color.Transparent,
            )
        }
    }
}

@Preview(locale = "en")
@Preview(locale = "ru")
@Composable
private fun HistogramOfferCardPreview() {
    PreviewTheme {
        HistogramOfferCard(
            onClick = {},
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
        )
    }
}
