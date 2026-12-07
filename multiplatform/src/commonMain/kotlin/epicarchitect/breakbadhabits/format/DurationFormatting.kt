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
import epicarchitect.breakbadhabits.resources.duration_days_count
import epicarchitect.breakbadhabits.resources.duration_hours
import epicarchitect.breakbadhabits.resources.duration_hours_count
import epicarchitect.breakbadhabits.resources.duration_minutes
import epicarchitect.breakbadhabits.resources.duration_minutes_count
import epicarchitect.breakbadhabits.resources.duration_seconds
import epicarchitect.breakbadhabits.uikit.PreviewTheme
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours

private const val DAYS_ACCURACY_ORDER = 1
private const val HOURS_ACCURACY_ORDER = 2
private const val MINUTES_ACCURACY_ORDER = 3
private const val SECONDS_ACCURACY_ORDER = 4

enum class Accuracy(val order: Int) {
    DAYS(DAYS_ACCURACY_ORDER),
    HOURS(HOURS_ACCURACY_ORDER),
    MINUTES(MINUTES_ACCURACY_ORDER),
    SECONDS(SECONDS_ACCURACY_ORDER),
}

internal enum class DurationPartUnit {
    Days,
    Hours,
    Minutes,
}

internal data class DurationPart(
    val amount: Int,
    val unit: DurationPartUnit,
)

internal fun durationParts(totalMinutes: Int): List<DurationPart> {
    val safeTotalMinutes = totalMinutes.coerceAtLeast(0)
    val days = safeTotalMinutes / 1440
    val hours = (safeTotalMinutes % 1440) / 60
    val minutes = safeTotalMinutes % 60
    return buildList {
        if (days > 0) add(DurationPart(amount = days, unit = DurationPartUnit.Days))
        if (hours > 0) add(DurationPart(amount = hours, unit = DurationPartUnit.Hours))
        if (minutes > 0 || isEmpty()) {
            add(DurationPart(amount = minutes, unit = DurationPartUnit.Minutes))
        }
    }
}

@Composable
fun Duration.formattedFull(): String {
    val texts = mutableListOf<String>()
    for (part in durationParts(inWholeMinutes.toInt())) {
        texts += when (part.unit) {
            DurationPartUnit.Days -> pluralStringResource(
                Res.plurals.duration_days_count,
                part.amount,
                part.amount,
            )

            DurationPartUnit.Hours -> pluralStringResource(
                Res.plurals.duration_hours_count,
                part.amount,
                part.amount,
            )

            DurationPartUnit.Minutes -> pluralStringResource(
                Res.plurals.duration_minutes_count,
                part.amount,
                part.amount,
            )
        }
    }
    return texts.joinToString(separator = " ")
}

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
    val showHours = shouldShowHours(daysVisible = showDays, hours = hours, accuracy = accuracy)
    val showMinutes = shouldShowMinutes(
        daysVisible = showDays,
        hoursVisible = showHours,
        minutes = minutes,
        accuracy = accuracy,
    )
    val showSeconds = shouldShowSeconds(
        daysVisible = showDays,
        hoursVisible = showHours,
        minutesVisible = showMinutes,
        accuracy = accuracy,
    )

    return buildList {
        if (showDays) add(days.toString() + daysText)
        if (showHours) add(hours.toString() + hoursText)
        if (showMinutes) add(minutes.toString() + minutesText)
        if (showSeconds) add(seconds.toString() + secondsText)
    }.joinToString(" ")
}

private fun shouldShowHours(
    daysVisible: Boolean,
    hours: Long,
    accuracy: Accuracy,
) = hours != 0L && (!daysVisible || accuracy.order > 1)

private fun shouldShowMinutes(
    daysVisible: Boolean,
    hoursVisible: Boolean,
    minutes: Long,
    accuracy: Accuracy,
) = minutes != 0L && ((!daysVisible && !hoursVisible) || accuracy.order > 2)

private fun shouldShowSeconds(
    daysVisible: Boolean,
    hoursVisible: Boolean,
    minutesVisible: Boolean,
    accuracy: Accuracy,
) = (!daysVisible && !hoursVisible && !minutesVisible) || accuracy.order >= SECONDS_ACCURACY_ORDER

@Preview(widthDp = 260, heightDp = 120, name = "Duration")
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
