@file:Suppress("MagicNumber")

package epicarchitect.breakbadhabits.screens.offers

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import epicarchitect.breakbadhabits.database.OfferInfo
import epicarchitect.breakbadhabits.infrastructure.AppDatabase
import epicarchitect.breakbadhabits.infrastructure.premiumStore
import epicarchitect.breakbadhabits.premium.PremiumState
import epicarchitect.breakbadhabits.resources.Res
import epicarchitect.breakbadhabits.resources.premium_offer_action
import epicarchitect.breakbadhabits.resources.risk_map_description
import epicarchitect.breakbadhabits.resources.risk_map_title
import epicarchitect.breakbadhabits.screens.habits.details.HabitDetailsRiskMapContent
import epicarchitect.breakbadhabits.screens.habits.details.HabitRiskMapData
import epicarchitect.breakbadhabits.uikit.PreviewTheme
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days

const val PremiumOfferRiskMapKey = "risk_map"

private val PremiumOfferCooldown = 7.days
private val RiskMapOfferData = HabitRiskMapData(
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
fun rememberRiskMapCanBeShown(): Boolean? {
    val info by remember {
        AppDatabase.offerInfoDao.get(PremiumOfferRiskMapKey)
            .map { it ?: OfferInfo(id = PremiumOfferRiskMapKey, dismissTime = null) }
    }.collectAsState(initial = null)
    val premiumState by premiumStore.premiumState.collectAsState()
    if (info == null || premiumState == PremiumState.Loading) return null
    val dismissTime = info?.dismissTime
    return premiumState !is PremiumState.Active &&
        (dismissTime == null || Clock.System.now() >= dismissTime + PremiumOfferCooldown)
}

@Composable
fun RiskMapOfferCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    PremiumOfferCard(
        title = stringResource(Res.string.risk_map_title),
        description = stringResource(Res.string.risk_map_description),
        actionText = stringResource(Res.string.premium_offer_action),
        onClick = onClick,
        onDismiss = {
            scope.launch {
                withContext(NonCancellable) {
                    AppDatabase.offerInfoDao.save(
                        OfferInfo(
                            id = PremiumOfferRiskMapKey,
                            dismissTime = Clock.System.now(),
                        ),
                    )
                }
            }
        },
        modifier = modifier,
    ) {
        Spacer(Modifier.height(12.dp))
        PremiumOfferSampleFrame(
            modifier = Modifier.padding(horizontal = 18.dp),
        ) {
            HabitDetailsRiskMapContent(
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
