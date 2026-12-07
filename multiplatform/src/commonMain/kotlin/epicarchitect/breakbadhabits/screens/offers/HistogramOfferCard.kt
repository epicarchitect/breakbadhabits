package epicarchitect.breakbadhabits.screens.offers

import androidx.compose.foundation.layout.fillMaxWidth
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
import epicarchitect.breakbadhabits.resources.abstinence_chart_premium_description
import epicarchitect.breakbadhabits.resources.abstinence_chart_title
import epicarchitect.breakbadhabits.resources.common_learn_more
import epicarchitect.breakbadhabits.uikit.PreviewTheme
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days

const val PREMIUM_OFFER_HISTOGRAM_KEY = "histogram"

private val PremiumOfferCooldown = 7.days

@Composable
fun rememberHistogramCanBeShown(): Boolean {
    val info by remember {
        AppDatabase.offerInfoDao.get(PREMIUM_OFFER_HISTOGRAM_KEY)
            .map { it ?: OfferInfo(PREMIUM_OFFER_HISTOGRAM_KEY, dismissTime = null) }
    }.collectAsState(initial = null)
    val premiumState by premiumStore.premiumState.collectAsState()
    val dismissTime = info?.dismissTime
    return info != null &&
        premiumState != PremiumState.Loading &&
        premiumState !is PremiumState.Active &&
        (dismissTime == null || Clock.System.now() >= dismissTime + PremiumOfferCooldown)
}

@Composable
fun HistogramOfferCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    PremiumOfferCard(
        title = stringResource(Res.string.abstinence_chart_title),
        description = stringResource(Res.string.abstinence_chart_premium_description),
        actionText = stringResource(Res.string.common_learn_more),
        onClick = onClick,
        onDismiss = {
            scope.launch {
                withContext(NonCancellable) {
                    AppDatabase.offerInfoDao.save(
                        OfferInfo(
                            id = PREMIUM_OFFER_HISTOGRAM_KEY,
                            dismissTime = Clock.System.now(),
                        ),
                    )
                }
            }
        },
        modifier = modifier,
    )
}

@Preview(widthDp = 360, heightDp = 380, name = "HistogramOfferCard")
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
