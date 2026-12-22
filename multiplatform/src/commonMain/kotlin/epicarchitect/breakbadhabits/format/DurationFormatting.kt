package epicarchitect.breakbadhabits.format

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import epicarchitect.breakbadhabits.datetime.daysPart
import epicarchitect.breakbadhabits.datetime.hoursPart
import epicarchitect.breakbadhabits.datetime.minutesPart
import epicarchitect.breakbadhabits.datetime.secondsPart
import epicarchitect.breakbadhabits.resources.Res
import epicarchitect.breakbadhabits.resources.duration_days
import epicarchitect.breakbadhabits.resources.duration_hours
import epicarchitect.breakbadhabits.resources.duration_minutes
import epicarchitect.breakbadhabits.resources.duration_seconds
import epicarchitect.breakbadhabits.uikit.PreviewTheme
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours

@Composable
fun Duration.formatted(accuracy: Accuracy = Accuracy.SECONDS) = formatted(
    accuracy = accuracy,
    daysText = stringResource(Res.string.duration_days),
    hoursText = stringResource(Res.string.duration_hours),
    minutesText = stringResource(Res.string.duration_minutes),
    secondsText = stringResource(Res.string.duration_seconds),
)

suspend fun Duration.formattedText(accuracy: Accuracy) = formatted(
    accuracy = accuracy,
    daysText = getString(Res.string.duration_days),
    hoursText = getString(Res.string.duration_hours),
    minutesText = getString(Res.string.duration_minutes),
    secondsText = getString(Res.string.duration_seconds),
)

fun Duration.formatted(
    accuracy: Accuracy,
    daysText: String,
    hoursText: String,
    minutesText: String,
    secondsText: String,
): String {
    val days = daysPart()
    val hours = hoursPart()
    val minutes = minutesPart()
    val seconds = secondsPart()

    val showDays = days != 0L
    val showHours = hours != 0L && (!showDays || accuracy >= Accuracy.HOURS)
    val showMinutes = minutes != 0L &&
        ((!showDays && !showHours) || accuracy >= Accuracy.MINUTES)
    val showSeconds = (!showDays && !showHours && !showMinutes) ||
        accuracy >= Accuracy.SECONDS

    val parts = mutableListOf<String>()
    if (showDays) parts += days.toString() + daysText
    if (showHours) parts += hours.toString() + hoursText
    if (showMinutes) parts += minutes.toString() + minutesText
    if (showSeconds) parts += seconds.toString() + secondsText
    return parts.joinToString(" ")
}

@Preview(locale = "en")
@Preview(locale = "ru")
@Composable
private fun DurationPreview() {
    PreviewTheme {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text((34.days + 4.hours).formatted(Accuracy.HOURS))
            Text((34.days + 4.hours).formatted(Accuracy.DAYS))
        }
    }
}
