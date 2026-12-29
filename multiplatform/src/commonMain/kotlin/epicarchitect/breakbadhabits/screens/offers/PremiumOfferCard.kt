package epicarchitect.breakbadhabits.screens.offers

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import epicarchitect.breakbadhabits.database.OfferInfo
import epicarchitect.breakbadhabits.infrastructure.AppDatabase
import epicarchitect.breakbadhabits.infrastructure.PremiumStore
import epicarchitect.breakbadhabits.premium.PremiumState
import epicarchitect.breakbadhabits.resources.Res
import epicarchitect.breakbadhabits.resources.premium_offer_sample_data
import epicarchitect.breakbadhabits.uikit.PreviewTheme
import epicarchitect.breakbadhabits.uikit.PrimaryButton
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days

internal val PremiumOfferCooldown = 7.days

@Composable
internal fun rememberOfferInfo(key: String): OfferInfo? {
    val info by remember(key) {
        AppDatabase.offerInfoDao.get(key).map {
            it ?: OfferInfo(id = key, dismissTime = null)
        }
    }.collectAsState(initial = null)
    return info
}

@Composable
internal fun rememberPremiumOfferCanBeShown(key: String): Boolean? {
    if (!PremiumStore.purchasesAvailable) return false
    val premiumState by PremiumStore.premiumState.collectAsState()
    if (premiumState == PremiumState.Loading) return null
    if (premiumState is PremiumState.Active) return false
    val info = rememberOfferInfo(key) ?: return null
    val dismissTime = info.dismissTime ?: return true
    return Clock.System.now() >= dismissTime + PremiumOfferCooldown
}

@Composable
internal fun rememberOfferDismissal(key: String): () -> Unit {
    val scope = rememberCoroutineScope()
    return remember(scope, key) {
        {
            scope.launch {
                withContext(NonCancellable) {
                    AppDatabase.offerInfoDao.save(
                        OfferInfo(
                            id = key,
                            dismissTime = Clock.System.now(),
                        ),
                    )
                }
            }
        }
    }
}

@Composable
fun PremiumOfferCard(
    title: String,
    description: String,
    actionText: String,
    onClick: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit = {},
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f),
        ),
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.30f),
        ),
    ) {
        Box(
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 18.dp),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp),
                ) {
                    PremiumOfferHeader(title = title)

                    Spacer(Modifier.height(16.dp))

                    Text(
                        text = description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                content()

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp),
                ) {
                    Spacer(Modifier.height(16.dp))

                    PrimaryButton(
                        modifier = Modifier.fillMaxWidth(),
                        text = actionText,
                        onClick = onClick,
                    )
                }
            }

            PremiumOfferDismissButton(onDismiss = onDismiss)
        }
    }
}

@Composable
fun PremiumOfferSampleFrame(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier = modifier) {
        Text(
            modifier = Modifier
                .align(Alignment.End)
                .padding(end = 12.dp, bottom = 4.dp),
            text = stringResource(Res.string.premium_offer_sample_data),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold,
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .border(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant,
                    shape = MaterialTheme.shapes.medium,
                ),
            content = content,
        )
    }
}

@Composable
private fun PremiumOfferHeader(title: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(end = 40.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            modifier = Modifier.size(18.dp),
            imageVector = Icons.Filled.Lock,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.width(8.dp))
        Text(
            modifier = Modifier.weight(1f),
            text = title,
            style = MaterialTheme.typography.titleMedium,
        )
    }
}

@Composable
private fun BoxScope.PremiumOfferDismissButton(onDismiss: () -> Unit) {
    IconButton(
        modifier = Modifier
            .align(Alignment.TopEnd)
            .padding(top = 2.dp, end = 2.dp),
        onClick = onDismiss,
    ) {
        Icon(
            modifier = Modifier.size(18.dp),
            imageVector = Icons.Filled.Close,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Preview(locale = "en")
@Preview(locale = "ru")
@Composable
private fun PremiumOfferCardPreview() {
    PreviewTheme {
        PremiumOfferCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            title = "Abstinence chart",
            description = "Full abstinence history, records, average duration, and breakdown by attempts " +
                "are available in premium.",
            actionText = "Open abstinence chart",
            onClick = {},
            onDismiss = {},
        )
    }
}
