package epicarchitect.breakbadhabits.uikit

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import epicarchitect.breakbadhabits.habits.HabitGoalDays
import epicarchitect.breakbadhabits.habits.HabitProgress
import epicarchitect.breakbadhabits.habits.HabitStage
import epicarchitect.breakbadhabits.habits.currentDay
import epicarchitect.breakbadhabits.habits.habitProgress
import epicarchitect.breakbadhabits.resources.Res
import epicarchitect.breakbadhabits.resources.habit_progress_days
import epicarchitect.breakbadhabits.resources.habit_progress_stage
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours

@Composable
fun HabitProgressBar(
    progress: HabitProgress?,
    modifier: Modifier = Modifier,
    showStageTitle: Boolean = true,
    showStageNumber: Boolean = true,
    showDays: Boolean = true,
) {
    Column(modifier) {
        if (progress != null && (showStageTitle || showDays)) {
            HabitProgressHeader(
                progress = progress,
                showStageTitle = showStageTitle,
                showStageNumber = showStageNumber,
                showDays = showDays,
            )
        }
        HabitProgressSegments(progress = progress)
    }
}

@Composable
private fun HabitProgressHeader(
    progress: HabitProgress,
    showStageTitle: Boolean,
    showStageNumber: Boolean,
    showDays: Boolean,
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (showStageTitle) {
                Text(
                    text = HabitProgressStageTitle(
                        progress = progress,
                        showStageNumber = showStageNumber,
                    ),
                    style = MaterialTheme.typography.labelMedium,
                )
            }
            if (showDays) {
                Text(
                    text = stringResource(
                        Res.string.habit_progress_days,
                        progress.currentDay,
                        HabitGoalDays,
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.height(4.dp))
    }
}

@Composable
private fun HabitProgressStageTitle(
    progress: HabitProgress,
    showStageNumber: Boolean,
): String = if (showStageNumber && progress.isComplete.not()) {
    stringResource(
        Res.string.habit_progress_stage,
        progress.stage.ordinal + 1,
        HabitStage.entries.size,
        progress.stage.title(),
    )
} else {
    progress.title()
}

@Composable
private fun HabitProgressSegments(progress: HabitProgress?) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        HabitStage.entries.forEach { stage ->
            HabitProgressSegment(progress = progress, stage = stage)
        }
    }
}

@Composable
private fun RowScope.HabitProgressSegment(
    progress: HabitProgress?,
    stage: HabitStage,
) {
    val trackColor = if (progress != null && stage == progress.stage) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
    } else {
        MaterialTheme.colorScheme.surfaceVariant
    }
    Box(
        modifier = Modifier
            .weight(stage.days.count().toFloat())
            .height(6.dp)
            .clip(MaterialTheme.shapes.extraLarge)
            .background(trackColor),
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(
                    fraction = segmentProgress(progress = progress, stage = stage),
                )
                .background(MaterialTheme.colorScheme.primary),
        )
    }
}

private fun segmentProgress(
    progress: HabitProgress?,
    stage: HabitStage,
) = when {
    progress == null -> 0f
    progress.isComplete || stage.ordinal < progress.stage.ordinal -> 1f
    stage == progress.stage -> progress.stageFraction
    else -> 0f
}

@Preview(widthDp = 360, heightDp = 220, name = "HabitProgressBar")
@Composable
private fun HabitProgressBarPreview() {
    PreviewTheme {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            HabitProgressBar(
                modifier = Modifier.fillMaxWidth(),
                progress = habitProgress(34.days + 4.hours),
            )
            HabitProgressBar(
                modifier = Modifier.fillMaxWidth(),
                progress = habitProgress(120.days),
            )
        }
    }
}
