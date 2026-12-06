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
import epicarchitect.breakbadhabits.infrastructure.PremiumStore
import epicarchitect.breakbadhabits.premium.PremiumState
import epicarchitect.breakbadhabits.resources.Res
import epicarchitect.breakbadhabits.resources.common_learn_more
import epicarchitect.breakbadhabits.resources.dashboard_habit_limit_description
import epicarchitect.breakbadhabits.resources.dashboard_habit_limit_title
import epicarchitect.breakbadhabits.uikit.PreviewTheme
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days

private const val FreeHabitLimit = 3L

fun isHabitLimitReached(
    habitsCount: Long,
    premiumState: PremiumState,
    purchasesAvailable: Boolean
): Boolean = premiumState != PremiumState.Loading &&
        purchasesAvailable &&
        premiumState !is PremiumState.Active &&
        habitsCount >= FreeHabitLimit

const val PremiumOfferHabitLimitKey = "habit_limit"

private val PremiumOfferCooldown = 7.days

@Composable
fun rememberHabitLimitOfferCanBeShown(): Boolean {
    val info by remember {
        AppDatabase.offerInfoDao.get(PremiumOfferHabitLimitKey)
            .map { it ?: OfferInfo(PremiumOfferHabitLimitKey, dismissTime = null) }
    }.collectAsState(initial = null)
    val habitsCount by remember {
        AppDatabase.habitsDao.countFlow()
    }.collectAsState(initial = null)
    val premiumState by PremiumStore.premiumState.collectAsState()
    val dismissTime = info?.dismissTime
    val count = habitsCount
    return info != null &&
            count != null &&
            isHabitLimitReached(
                habitsCount = count,
                premiumState = premiumState,
                purchasesAvailable = PremiumStore.purchasesAvailable
            ) &&
            (dismissTime == null || Clock.System.now() >= dismissTime + PremiumOfferCooldown)
}

@Composable
fun HabitLimitOfferCard(
    onClick: () -> Unit,
    modifier: Modifier
) {
    val scope = rememberCoroutineScope()
    PremiumOfferCard(
        title = stringResource(Res.string.dashboard_habit_limit_title),
        description = stringResource(Res.string.dashboard_habit_limit_description),
        actionText = stringResource(Res.string.common_learn_more),
        onClick = onClick,
        onDismiss = {
            scope.launch {
                withContext(NonCancellable) {
                    AppDatabase.offerInfoDao.save(
                        OfferInfo(
                            id = PremiumOfferHabitLimitKey,
                            dismissTime = Clock.System.now()
                        )
                    )
                }
            }
        },
        modifier = modifier
    )
}

@Preview(widthDp = 360, heightDp = 380, name = "HabitLimitOfferCard")
@Composable
private fun HabitLimitOfferCardPreview() {
    PreviewTheme {
        HabitLimitOfferCard(
            onClick = {},
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        )
    }
}
