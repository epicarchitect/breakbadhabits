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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import epicarchitect.breakbadhabits.database.OfferInfo
import epicarchitect.breakbadhabits.infrastructure.AppDatabase
import epicarchitect.breakbadhabits.infrastructure.premiumStore
import epicarchitect.breakbadhabits.premium.PremiumState
import epicarchitect.breakbadhabits.resources.Res
import epicarchitect.breakbadhabits.resources.abstinence_chart_premium_description
import epicarchitect.breakbadhabits.resources.abstinence_chart_title
import epicarchitect.breakbadhabits.resources.premium_offer_action
import epicarchitect.breakbadhabits.screens.habits.details.HabitDetailsHistogramContent
import epicarchitect.breakbadhabits.uikit.PreviewTheme
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours

const val PremiumOfferHistogramKey = "histogram"

private val PremiumOfferCooldown = 7.days
private val HistogramOfferValues = listOf(3, 8, 5, 10, 7, 4, 9, 12, 6)
    .map { it.hours.inWholeSeconds.toFloat() }

@Composable
fun rememberHistogramCanBeShown(): Boolean? {
    val info by remember {
        AppDatabase.offerInfoDao.get(PremiumOfferHistogramKey)
            .map { it ?: OfferInfo(id = PremiumOfferHistogramKey, dismissTime = null) }
    }.collectAsState(initial = null)
    val premiumState by premiumStore.premiumState.collectAsState()
    if (info == null || premiumState == PremiumState.Loading) return null
    val dismissTime = info?.dismissTime
    return premiumState !is PremiumState.Active &&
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
        actionText = stringResource(Res.string.premium_offer_action),
        onClick = onClick,
        onDismiss = {
            scope.launch {
                withContext(NonCancellable) {
                    AppDatabase.offerInfoDao.save(
                        OfferInfo(
                            id = PremiumOfferHistogramKey,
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
            HabitDetailsHistogramContent(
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
