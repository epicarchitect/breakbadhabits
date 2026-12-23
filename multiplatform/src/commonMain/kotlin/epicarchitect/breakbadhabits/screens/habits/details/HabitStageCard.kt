package epicarchitect.breakbadhabits.screens.habits.details

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import epicarchitect.breakbadhabits.datetime.duration
import epicarchitect.breakbadhabits.format.Accuracy
import epicarchitect.breakbadhabits.format.formatted
import epicarchitect.breakbadhabits.habits.HabitProgress
import epicarchitect.breakbadhabits.habits.HabitStage
import epicarchitect.breakbadhabits.habits.habitProgress
import epicarchitect.breakbadhabits.resources.Res
import epicarchitect.breakbadhabits.resources.habit_details_current_progress
import epicarchitect.breakbadhabits.resources.habit_details_without_slips
import epicarchitect.breakbadhabits.resources.habit_record_slip
import epicarchitect.breakbadhabits.resources.habit_stage_days_current
import epicarchitect.breakbadhabits.resources.habit_stage_days_done
import epicarchitect.breakbadhabits.resources.habit_stage_days_total
import epicarchitect.breakbadhabits.uikit.PreviewTheme
import epicarchitect.breakbadhabits.uikit.SecondaryButton
import epicarchitect.breakbadhabits.uikit.description
import epicarchitect.breakbadhabits.uikit.titleResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

@Composable
fun HabitStageCard(
    lastEventEndTime: Instant,
    currentTime: () -> Instant,
    onRecordSlip: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
        ) {
            Text(
                text = stringResource(Res.string.habit_details_current_progress),
                style = MaterialTheme.typography.titleMedium,
            )

            Spacer(Modifier.height(12.dp))

            HabitStageProgress(
                lastEventEndTime = lastEventEndTime,
                currentTime = currentTime,
            )

            Spacer(Modifier.height(16.dp))

            SecondaryButton(
                text = stringResource(Res.string.habit_record_slip),
                onClick = onRecordSlip,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun HabitStageProgress(
    lastEventEndTime: Instant,
    currentTime: () -> Instant,
) {
    val duration = (lastEventEndTime..currentTime()).duration()
    val progress = habitProgress(duration)
    val formatted = duration.formatted(Accuracy.SECONDS)
    val firstSpace = formatted.indexOf(' ')
    val leading = if (firstSpace == -1) formatted else formatted.take(firstSpace)
    val remainder = if (firstSpace == -1) null else formatted.substring(firstSpace + 1)

    Column {
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = leading,
                style = MaterialTheme.typography.titleLarge,
            )
            if (remainder != null) {
                Spacer(Modifier.width(6.dp))
                Text(
                    text = remainder,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.width(6.dp))
            Text(
                text = stringResource(Res.string.habit_details_without_slips),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(12.dp))
        HabitStage.entries.forEachIndexed { index, stage ->
            StageRow(
                stage = stage,
                progress = progress,
                isLast = index == HabitStage.entries.lastIndex,
            )
        }
    }
}

@Composable
private fun StageRow(
    stage: HabitStage,
    progress: HabitProgress,
    isLast: Boolean,
) {
    val isDone = progress.isComplete || stage.ordinal < progress.stage.ordinal
    val isCurrent = !progress.isComplete && stage == progress.stage
    val total = stage.days.count()

    Row(Modifier.height(IntrinsicSize.Min)) {
        StageRail(
            done = isDone,
            current = isCurrent,
            isLast = isLast,
            fraction = stageFraction(
                progress = progress,
                isDone = isDone,
                isCurrent = isCurrent,
            ),
            modifier = Modifier
                .width(20.dp)
                .fillMaxHeight(),
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(
                    start = 10.dp,
                    bottom = if (isLast) 0.dp else 12.dp,
                ),
        ) {
            StageRowHeader(
                stage = stage,
                progress = progress,
                isDone = isDone,
                isCurrent = isCurrent,
                total = total,
            )
            if (isCurrent) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stage.description(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

private fun stageFraction(
    progress: HabitProgress,
    isDone: Boolean,
    isCurrent: Boolean,
) = when {
    isCurrent -> progress.stageFraction
    isDone -> 1f
    else -> 0f
}

@Composable
private fun StageRowHeader(
    stage: HabitStage,
    progress: HabitProgress,
    isDone: Boolean,
    isCurrent: Boolean,
    total: Int,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = stringResource(stage.titleResource()),
            modifier = Modifier.weight(weight = 1f, fill = false),
            style = MaterialTheme.typography.bodyMedium,
            color = when {
                isCurrent -> MaterialTheme.colorScheme.onSurface
                isDone -> MaterialTheme.colorScheme.onSurfaceVariant
                else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
            },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )

        Spacer(Modifier.width(8.dp))

        StageDaysBadge(
            progress = progress,
            isDone = isDone,
            isCurrent = isCurrent,
            total = total,
        )
    }
}

@Composable
private fun StageDaysBadge(
    progress: HabitProgress,
    isDone: Boolean,
    isCurrent: Boolean,
    total: Int,
) {
    Text(
        modifier = Modifier
            .background(
                color = if (isCurrent) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.20f)
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                },
                shape = MaterialTheme.shapes.extraLarge,
            )
            .padding(horizontal = 9.dp, vertical = 4.dp),
        text = stageDaysText(
            progress = progress,
            isDone = isDone,
            isCurrent = isCurrent,
            total = total,
        ),
        style = MaterialTheme.typography.labelSmall,
        color = if (isCurrent) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        maxLines = 1,
    )
}

@Composable
private fun stageDaysText(
    progress: HabitProgress,
    isDone: Boolean,
    isCurrent: Boolean,
    total: Int,
) = when {
    isDone -> pluralStringResource(
        Res.plurals.habit_stage_days_done,
        total,
        total,
    )

    isCurrent -> stringResource(
        Res.string.habit_stage_days_current,
        progress.days - progress.stage.days.first + 1,
        total,
    )

    else -> pluralStringResource(
        Res.plurals.habit_stage_days_total,
        total,
        total,
    )
}

@Composable
private fun StageRail(
    done: Boolean,
    current: Boolean,
    isLast: Boolean,
    fraction: Float,
    modifier: Modifier = Modifier,
) {
    val primary = MaterialTheme.colorScheme.primary

    Box(modifier) {
        if (!isLast) {
            StageRailLine(
                done = done,
                current = current,
                fraction = fraction,
                primary = primary,
            )
        }
        StageRailDot(
            done = done,
            current = current,
            primary = primary,
        )
    }
}

@Composable
private fun BoxScope.StageRailLine(
    done: Boolean,
    current: Boolean,
    fraction: Float,
    primary: Color,
) {
    Box(
        modifier = Modifier
            .align(Alignment.TopCenter)
            .padding(top = 20.dp)
            .fillMaxHeight()
            .width(2.dp)
            .background(
                if (done) {
                    primary.copy(alpha = 0.35f)
                } else {
                    MaterialTheme.colorScheme.surfaceVariant
                },
            ),
    )

    if (current) {
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 20.dp)
                .fillMaxHeight(fraction)
                .width(2.dp)
                .background(primary),
        )
    }
}

private fun Modifier.stageRailDotGlow(
    current: Boolean,
    primary: Color,
): Modifier = if (current) {
    drawWithCache {
        val inner = size.minDimension / 2f
        val outer = inner + 16.dp.toPx()
        val center = Offset(x = size.width / 2f, y = size.height / 2f)
        val brush = Brush.radialGradient(
            colorStops = arrayOf(
                0f to primary.copy(alpha = 0.5f),
                10f / 26f to primary.copy(alpha = 0.32f),
                14f / 26f to primary.copy(alpha = 0.19f),
                18f / 26f to primary.copy(alpha = 0.09f),
                22f / 26f to primary.copy(alpha = 0.03f),
                1f to primary.copy(alpha = 0f),
            ),
            center = center,
            radius = outer,
        )
        onDrawBehind {
            drawCircle(
                brush = brush,
                radius = outer,
                center = center,
            )
        }
    }
} else {
    this
}

@Composable
private fun BoxScope.StageRailDot(
    done: Boolean,
    current: Boolean,
    primary: Color,
) {
    Box(
        modifier = Modifier
            .align(Alignment.TopCenter)
            .size(20.dp)
            .stageRailDotGlow(current = current, primary = primary)
            .clip(CircleShape)
            .background(
                when {
                    done -> primary.copy(alpha = 0.55f)
                    current -> MaterialTheme.colorScheme.surfaceContainerLow
                    else -> MaterialTheme.colorScheme.surfaceVariant
                },
            )
            .then(
                when {
                    current -> Modifier.border(
                        width = 2.dp,
                        color = primary,
                        shape = CircleShape,
                    )

                    done -> Modifier

                    else -> Modifier.border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant,
                        shape = CircleShape,
                    )
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (done) {
            Icon(
                imageVector = Icons.Filled.Check,
                contentDescription = null,
                modifier = Modifier.size(12.dp),
                tint = MaterialTheme.colorScheme.onPrimary,
            )
        }
    }
}

@Preview(locale = "en")
@Preview(locale = "ru")
@Composable
private fun HabitStageCardPreview() {
    PreviewTheme {
        HabitStageCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            lastEventEndTime = Clock.System.now() - 34.days - 4.hours,
            currentTime = { Clock.System.now() },
            onRecordSlip = {},
        )
    }
}

@Preview(locale = "en")
@Preview(locale = "ru")
@Composable
private fun HabitStageCardHoursPreview() {
    PreviewTheme {
        HabitStageCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            lastEventEndTime = Clock.System.now() - 4.hours - 5.minutes - 6.seconds,
            currentTime = { Clock.System.now() },
            onRecordSlip = {},
        )
    }
}

@Preview(locale = "en")
@Preview(locale = "ru")
@Composable
private fun HabitStageCardSecondsPreview() {
    PreviewTheme {
        HabitStageCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            lastEventEndTime = Clock.System.now() - 6.seconds,
            currentTime = { Clock.System.now() },
            onRecordSlip = {},
        )
    }
}

@Preview(locale = "en")
@Preview(locale = "ru")
@Composable
private fun HabitStageCardCompletePreview() {
    PreviewTheme {
        HabitStageCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            lastEventEndTime = Clock.System.now() - 120.days,
            currentTime = { Clock.System.now() },
            onRecordSlip = {},
        )
    }
}
