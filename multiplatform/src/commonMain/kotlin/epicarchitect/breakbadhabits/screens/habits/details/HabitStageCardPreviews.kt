@file:Suppress("MagicNumber")

package epicarchitect.breakbadhabits.screens.habits.details

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import epicarchitect.breakbadhabits.habits.habitProgress
import epicarchitect.breakbadhabits.uikit.PreviewTheme
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

@Preview(widthDp = 360, heightDp = 480, name = "HabitStageCard current")
@Composable
private fun HabitStageCardPreview() {
    PreviewTheme {
        HabitStageCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            progress = habitProgress(34.days + 4.hours),
            duration = 34.days + 4.hours,
            onRecordSlip = {},
        )
    }
}

@Preview(widthDp = 360, heightDp = 480, name = "HabitStageCard hours")
@Composable
private fun HabitStageCardHoursPreview() {
    val duration = 4.hours + 5.minutes + 6.seconds
    PreviewTheme {
        HabitStageCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            progress = habitProgress(duration),
            duration = duration,
            onRecordSlip = {},
        )
    }
}

@Preview(widthDp = 360, heightDp = 480, name = "HabitStageCard seconds")
@Composable
private fun HabitStageCardSecondsPreview() {
    val duration = 6.seconds
    PreviewTheme {
        HabitStageCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            progress = habitProgress(duration),
            duration = duration,
            onRecordSlip = {},
        )
    }
}

@Preview(widthDp = 360, heightDp = 440, name = "HabitStageCard complete")
@Composable
private fun HabitStageCardCompletePreview() {
    PreviewTheme {
        HabitStageCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            progress = habitProgress(120.days),
            duration = 120.days,
            onRecordSlip = {},
        )
    }
}
