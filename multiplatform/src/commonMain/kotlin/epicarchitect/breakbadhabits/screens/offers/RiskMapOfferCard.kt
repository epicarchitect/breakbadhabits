package epicarchitect.breakbadhabits.screens.offers

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import epicarchitect.breakbadhabits.resources.Res
import epicarchitect.breakbadhabits.resources.premium_offer_action
import epicarchitect.breakbadhabits.resources.risk_map_description
import epicarchitect.breakbadhabits.resources.risk_map_title
import epicarchitect.breakbadhabits.uikit.PreviewTheme
import epicarchitect.breakbadhabits.uikit.RiskMapContent
import epicarchitect.breakbadhabits.uikit.RiskMapData
import org.jetbrains.compose.resources.stringResource

const val PremiumOfferRiskMapKey = "risk_map"

private val RiskMapOfferData = RiskMapData(
    highlightedCells = mapOf(
        0 to 4,
        1 to 2,
        10 to 5,
        11 to 3,
        19 to 4,
    ),
    maxCount = 5,
)

@Composable
fun rememberRiskMapCanBeShown(): Boolean? = rememberPremiumOfferCanBeShown(PremiumOfferRiskMapKey)

@Composable
fun RiskMapOfferCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    PremiumOfferCard(
        title = stringResource(Res.string.risk_map_title),
        description = stringResource(Res.string.risk_map_description),
        actionText = stringResource(Res.string.premium_offer_action),
        onClick = onClick,
        onDismiss = rememberOfferDismissal(PremiumOfferRiskMapKey),
        modifier = modifier,
    ) {
        Spacer(Modifier.height(12.dp))
        PremiumOfferSampleFrame(
            modifier = Modifier.padding(horizontal = 18.dp),
        ) {
            RiskMapContent(
                modifier = Modifier.padding(12.dp),
                riskMap = RiskMapOfferData,
            )
        }
    }
}

@Preview(locale = "en")
@Preview(locale = "ru")
@Composable
private fun RiskMapOfferCardPreview() {
    PreviewTheme {
        RiskMapOfferCard(
            onClick = {},
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
        )
    }
}
