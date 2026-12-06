package epicarchitect.breakbadhabits.screens.offers

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import epicarchitect.breakbadhabits.database.OfferInfo
import epicarchitect.breakbadhabits.infrastructure.AnalyticsOperator
import epicarchitect.breakbadhabits.infrastructure.AppBuildConfig
import epicarchitect.breakbadhabits.infrastructure.AppDatabase
import epicarchitect.breakbadhabits.infrastructure.AppPlatform
import epicarchitect.breakbadhabits.resources.Res
import epicarchitect.breakbadhabits.resources.dashboard_analytics_description
import epicarchitect.breakbadhabits.resources.dashboard_analytics_enable
import epicarchitect.breakbadhabits.resources.dashboard_analytics_not_now
import epicarchitect.breakbadhabits.resources.dashboard_analytics_title
import epicarchitect.breakbadhabits.uikit.PreviewTheme
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days

const val AnalyticsOfferKey = "analytics"

private val AnalyticsOfferCooldown = 14.days

@Composable
fun rememberAnalyticsOfferCanBeShown(): Boolean {
    val info by remember {
        AppDatabase.offerInfoDao.get(AnalyticsOfferKey)
            .map { it ?: OfferInfo(AnalyticsOfferKey, dismissTime = null) }
    }.collectAsState(initial = null)
    val analyticsEnabled by AnalyticsOperator.isEnabled.collectAsState()
    val dismissTime = info?.dismissTime
    return info != null &&
            AppBuildConfig.platform != AppPlatform.Ios &&
            analyticsEnabled.not() &&
            (dismissTime == null || Clock.System.now() >= dismissTime + AnalyticsOfferCooldown)
}

@Composable
fun AnalyticsOfferCard(
    modifier: Modifier
) {
    val scope = rememberCoroutineScope()
    Card(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, top = 14.dp, end = 16.dp, bottom = 6.dp)
        ) {
            Text(
                text = stringResource(Res.string.dashboard_analytics_title),
                style = MaterialTheme.typography.titleSmall
            )

            Spacer(Modifier.height(5.dp))

            Text(
                text = stringResource(Res.string.dashboard_analytics_description),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(Modifier.height(2.dp))

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(
                    space = 4.dp,
                    alignment = Alignment.End
                )
            ) {
                TextButton(
                    onClick = {
                        scope.launch {
                            withContext(NonCancellable) {
                                AppDatabase.offerInfoDao.save(
                                    OfferInfo(
                                        id = AnalyticsOfferKey,
                                        dismissTime = Clock.System.now()
                                    )
                                )
                            }
                        }
                    },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                ) {
                    Text(
                        text = stringResource(Res.string.dashboard_analytics_not_now),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
                TextButton(
                    onClick = {
                        AnalyticsOperator.setEnabled(true)
                    },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.primary
                    )
                ) {
                    Text(
                        text = stringResource(Res.string.dashboard_analytics_enable),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Preview(widthDp = 360, heightDp = 220, name = "Analytics offer")
@Preview(widthDp = 320, heightDp = 380, fontScale = 1.5f, name = "Analytics offer 1.5x")
@Composable
private fun AnalyticsOfferCardPreview() {
    PreviewTheme {
        AnalyticsOfferCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        )
    }
}
