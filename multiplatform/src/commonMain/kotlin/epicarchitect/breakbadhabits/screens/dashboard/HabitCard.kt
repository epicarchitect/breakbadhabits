package epicarchitect.breakbadhabits.screens.dashboard

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.computedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import epicarchitect.breakbadhabits.database.Habit
import epicarchitect.breakbadhabits.database.HabitWithLastEvent
import epicarchitect.breakbadhabits.datetime.duration
import epicarchitect.breakbadhabits.format.Accuracy
import epicarchitect.breakbadhabits.format.formatted
import epicarchitect.breakbadhabits.habits.HabitIcons
import epicarchitect.breakbadhabits.habits.habitProgress
import epicarchitect.breakbadhabits.resources.Res
import epicarchitect.breakbadhabits.resources.habit_freedom
import epicarchitect.breakbadhabits.resources.habit_has_no_events
import epicarchitect.breakbadhabits.uikit.AppIconTile
import epicarchitect.breakbadhabits.uikit.HabitProgressBar
import epicarchitect.breakbadhabits.uikit.PreviewTheme
import epicarchitect.breakbadhabits.uikit.titleResource
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlin.uuid.Uuid

@Composable
fun HabitCard(
    habitWithLastEvent: HabitWithLastEvent,
    currentTime: () -> Instant,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    dragHandleModifier: Modifier = Modifier,
    interactionSource: MutableInteractionSource? = null,
) {
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        interactionSource = interactionSource,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .then(dragHandleModifier),
        ) {
            HabitCardContent(
                habitWithLastEvent = habitWithLastEvent,
                currentTime = currentTime,
            )
        }
    }
}

@Composable
private fun HabitCardContent(
    habitWithLastEvent: HabitWithLastEvent,
    currentTime: () -> Instant,
) {
    val density = LocalDensity.current
    val typography = MaterialTheme.typography
    val textMeasurer = rememberTextMeasurer()
    val timerSlotMinHeight = remember(
        density,
        typography,
        textMeasurer,
    ) {
        with(density) {
            val headlineHeight = textMeasurer.measure(
                text = AnnotatedString("00d"),
                style = typography.headlineSmall,
                maxLines = 1,
            ).size.height.toDp()
            val bodyHeight = textMeasurer.measure(
                text = AnnotatedString("00h 00m 00s"),
                style = typography.bodySmall,
                maxLines = 1,
            ).size.height.toDp()
            headlineHeight + bodyHeight + 1.dp
        }
    }

    Column(
        modifier = Modifier.padding(
            horizontal = 18.dp,
            vertical = 16.dp,
        ),
    ) {
        HabitCardHeader(
            habitWithLastEvent = habitWithLastEvent,
            currentTime = currentTime,
            minHeight = timerSlotMinHeight,
        )

        Spacer(Modifier.height(10.dp))
        HabitCardProgress(
            habitWithLastEvent = habitWithLastEvent,
            currentTime = currentTime,
        )
    }
}

@Composable
private fun HabitCardHeader(
    habitWithLastEvent: HabitWithLastEvent,
    currentTime: () -> Instant,
    minHeight: Dp,
) {
    val lastEventEndTime = habitWithLastEvent.lastEventEndTime
    Row(
        modifier = Modifier.heightIn(min = minHeight),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppIconTile(
            imageVector = HabitIcons.getById(habitWithLastEvent.habit.iconId).imageVector,
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(start = 12.dp),
        ) {
            Text(
                text = habitWithLastEvent.habit.name,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                overflow = TextOverflow.Ellipsis,
                maxLines = 1,
            )
            Spacer(Modifier.height(2.dp))
            HabitCardProgressText(
                lastEventEndTime = lastEventEndTime,
                currentTime = currentTime,
            )
        }
        if (lastEventEndTime != null) {
            Spacer(Modifier.width(12.dp))
            TimerText(
                lastEventEndTime = lastEventEndTime,
                currentTime = currentTime,
            )
        }
    }
}

@Composable
private fun HabitCardProgressText(
    lastEventEndTime: Instant?,
    currentTime: () -> Instant,
) {
    val text = if (lastEventEndTime == null) {
        stringResource(Res.string.habit_has_no_events)
    } else {
        val status by remember(lastEventEndTime, currentTime) {
            computedStateOf {
                val progress = habitProgress((lastEventEndTime..currentTime()).duration())
                progress.isComplete to progress.stage
            }
        }
        val (isComplete, stage) = status
        stringResource(if (isComplete) Res.string.habit_freedom else stage.titleResource())
    }
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        overflow = TextOverflow.Ellipsis,
        maxLines = 1,
    )
}

@Composable
private fun HabitCardProgress(
    habitWithLastEvent: HabitWithLastEvent,
    currentTime: () -> Instant,
) {
    val lastEventEndTime = habitWithLastEvent.lastEventEndTime
    val progress by remember(lastEventEndTime, currentTime) {
        computedStateOf {
            lastEventEndTime?.let { endTime ->
                habitProgress((endTime..currentTime()).duration())
            }
        }
    }
    HabitProgressBar(
        progress = progress,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun TimerText(
    lastEventEndTime: Instant,
    currentTime: () -> Instant,
) {
    val duration = (lastEventEndTime..currentTime()).duration()
    val formatted = duration.formatted(Accuracy.SECONDS)
    val firstSpace = formatted.indexOf(' ')

    if (firstSpace == -1) {
        Text(
            text = formatted,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
        )
    } else {
        Column(
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(1.dp),
        ) {
            Text(
                text = formatted.take(firstSpace),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                text = formatted.substring(firstSpace + 1),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Preview(locale = "en")
@Preview(locale = "ru")
@Composable
private fun HabitCardActivePreview() {
    PreviewTheme {
        HabitCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            habitWithLastEvent = HabitWithLastEvent(
                habit = Habit(
                    id = Uuid.random(),
                    name = "Курение",
                    iconId = 0,
                ),
                lastEventEndTime = Clock.System.now() - 34.days - 4.hours,
            ),
            currentTime = { Clock.System.now() },
            onClick = {},
        )
    }
}

@Preview(locale = "en")
@Preview(locale = "ru")
@Composable
private fun HabitCardFreedomPreview() {
    PreviewTheme {
        HabitCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            habitWithLastEvent = HabitWithLastEvent(
                habit = Habit(
                    id = Uuid.random(),
                    name = "Курение",
                    iconId = 0,
                ),
                lastEventEndTime = Clock.System.now() - 100.days,
            ),
            currentTime = { Clock.System.now() },
            onClick = {},
        )
    }
}

@Preview(locale = "en")
@Preview(locale = "ru")
@Composable
private fun HabitCardHoursPreview() {
    PreviewTheme {
        HabitCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            habitWithLastEvent = HabitWithLastEvent(
                habit = Habit(
                    id = Uuid.random(),
                    name = "Курение",
                    iconId = 0,
                ),
                lastEventEndTime = Clock.System.now() - 2.hours - 2.minutes - 2.seconds,
            ),
            currentTime = { Clock.System.now() },
            onClick = {},
        )
    }
}

@Preview(locale = "en")
@Preview(locale = "ru")
@Composable
private fun HabitCardSecondsPreview() {
    PreviewTheme {
        HabitCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            habitWithLastEvent = HabitWithLastEvent(
                habit = Habit(
                    id = Uuid.random(),
                    name = "Курение",
                    iconId = 0,
                ),
                lastEventEndTime = Clock.System.now() - 2.seconds,
            ),
            currentTime = { Clock.System.now() },
            onClick = {},
        )
    }
}

@Preview(locale = "en")
@Preview(locale = "ru")
@Composable
private fun HabitCardEmptyPreview() {
    PreviewTheme {
        HabitCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            habitWithLastEvent = HabitWithLastEvent(
                habit = Habit(
                    id = Uuid.random(),
                    name = "Сладкое",
                    iconId = 2,
                ),
                lastEventEndTime = null,
            ),
            currentTime = { Clock.System.now() },
            onClick = {},
        )
    }
}
