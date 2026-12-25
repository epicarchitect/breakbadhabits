package epicarchitect.breakbadhabits.screens.habits.details

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import epicarchitect.breakbadhabits.datetime.duration
import epicarchitect.breakbadhabits.habits.habitAbstinenceRangesByFailedRanges
import epicarchitect.breakbadhabits.infrastructure.rememberTicksState
import epicarchitect.breakbadhabits.resources.Res
import epicarchitect.breakbadhabits.resources.abstinence_chart_title
import epicarchitect.breakbadhabits.uikit.HistogramContent
import epicarchitect.breakbadhabits.uikit.PreviewTheme
import org.jetbrains.compose.resources.stringResource

@Composable
fun HabitDetailsHistogramCard(
    state: HabitDetailsScreenState,
    modifier: Modifier = Modifier,
) {
    val failedRanges = state.failedRanges
    val lastFailedEnd = failedRanges.lastOrNull()?.endInclusive
    val completedValues = remember(failedRanges) {
        if (lastFailedEnd == null) {
            emptyList()
        } else {
            habitAbstinenceRangesByFailedRanges(
                failedRanges = failedRanges,
                currentTime = lastFailedEnd,
            ).dropLast(1).map { it.duration().inWholeSeconds.toFloat() }
        }
    }
    val currentTime by rememberTicksState()
    val currentTimeValue = currentTime
    val values = remember(completedValues, lastFailedEnd, currentTimeValue) {
        if (lastFailedEnd == null) {
            emptyList()
        } else {
            completedValues + (lastFailedEnd..currentTimeValue).duration().inWholeSeconds.toFloat()
        }
    }

    Card(
        modifier = modifier.fillMaxWidth(),
    ) {
        if (values.isNotEmpty()) {
            Column(
                modifier = Modifier.padding(vertical = 18.dp),
            ) {
                Column(Modifier.padding(horizontal = 18.dp)) {
                    Text(
                        text = stringResource(Res.string.abstinence_chart_title),
                        style = MaterialTheme.typography.titleMedium,
                    )

                    Spacer(Modifier.height(4.dp))
                }

                HistogramContent(values = values)
            }
        }
    }
}

@Preview(locale = "en")
@Preview(locale = "ru")
@Composable
private fun HabitDetailsHistogramCardPreview() {
    PreviewTheme {
        HabitDetailsHistogramCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            state = previewHabitState(),
        )
    }
}
