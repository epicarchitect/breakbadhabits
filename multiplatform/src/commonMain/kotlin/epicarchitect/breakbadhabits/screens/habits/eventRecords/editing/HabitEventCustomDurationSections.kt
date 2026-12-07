package epicarchitect.breakbadhabits.screens.habits.eventRecords.editing

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import epicarchitect.breakbadhabits.format.formatted
import epicarchitect.breakbadhabits.format.formattedFull
import epicarchitect.breakbadhabits.resources.Res
import epicarchitect.breakbadhabits.resources.cancel
import epicarchitect.breakbadhabits.resources.event_duration_days
import epicarchitect.breakbadhabits.resources.event_duration_done
import epicarchitect.breakbadhabits.resources.event_duration_hours
import epicarchitect.breakbadhabits.resources.event_duration_minutes
import epicarchitect.breakbadhabits.resources.event_duration_title
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

private const val MaxDaysDigits = 3
private const val MaxHours = 23
private const val MaxMinutes = 59
private const val DefaultDurationMinutes = 30
private const val MinutesPerDay = 1440
private const val MinutesPerHour = 60

internal data class CustomDurationDialogState(
    val fields: CustomDurationFields,
    val start: Instant,
    val timeZone: TimeZone,
    val durationMinutes: Int,
    val errorText: String?,
)

internal data class CustomDurationFields(
    val daysText: String,
    val hoursText: String,
    val minutesText: String,
    val showDays: Boolean,
    val showHours: Boolean,
)

@Composable
internal fun CustomDurationDialogBody(
    state: CustomDurationDialogState,
    onFieldsChange: (CustomDurationFields) -> Unit,
    onDismiss: () -> Unit,
    onDone: () -> Unit,
) {
    Column(
        modifier = Modifier
            .widthIn(max = 360.dp)
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
    ) {
        Text(
            text = stringResource(Res.string.event_duration_title),
            style = MaterialTheme.typography.titleLarge,
        )

        Spacer(Modifier.height(12.dp))

        CustomDurationFieldsSection(
            fields = state.fields,
            onFieldsChange = onFieldsChange,
        )

        Spacer(Modifier.height(12.dp))

        CustomDurationPreview(
            start = state.start,
            timeZone = state.timeZone,
            durationMinutes = state.durationMinutes,
        )

        state.errorText?.let {
            FormError(it)
        }

        Spacer(Modifier.height(16.dp))

        CustomDurationActions(
            onDismiss = onDismiss,
            onDone = onDone,
        )
    }
}

@Composable
private fun CustomDurationFieldsSection(
    fields: CustomDurationFields,
    onFieldsChange: (CustomDurationFields) -> Unit,
) {
    Column {
        if (fields.showDays) {
            OutlinedTextField(
                modifier = Modifier.fillMaxWidth(),
                value = fields.daysText,
                onValueChange = {
                    onFieldsChange(fields.copy(daysText = it.filter(Char::isDigit).take(MaxDaysDigits)))
                },
                label = { Text(stringResource(Res.string.event_duration_days)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
            )

            Spacer(Modifier.height(8.dp))
        }

        if (fields.showHours) {
            OutlinedTextField(
                modifier = Modifier.fillMaxWidth(),
                value = fields.hoursText,
                onValueChange = {
                    onFieldsChange(
                        fields.copy(
                            hoursText = limitDurationValue(value = it, maxValue = MaxHours),
                        ),
                    )
                },
                label = { Text(stringResource(Res.string.event_duration_hours)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
            )

            Spacer(Modifier.height(8.dp))
        }

        OutlinedTextField(
            modifier = Modifier.fillMaxWidth(),
            value = fields.minutesText,
            onValueChange = {
                onFieldsChange(
                    fields.copy(
                        minutesText = limitDurationValue(value = it, maxValue = MaxMinutes),
                    ),
                )
            },
            label = { Text(stringResource(Res.string.event_duration_minutes)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
        )
    }
}

@Composable
private fun CustomDurationPreview(
    start: Instant,
    timeZone: TimeZone,
    durationMinutes: Int,
) {
    val durationPreview = durationRange(start = start, duration = durationMinutes.minutes)
    val startLocal = start.toLocalDateTime(timeZone)
    val endLocal = durationPreview.endInclusive.toLocalDateTime(timeZone)
    val sameDate = startLocal.date == endLocal.date
    val startText = if (sameDate) {
        startLocal.time.formatted()
    } else {
        startLocal.formatted()
    }
    val endText = if (sameDate) {
        endLocal.time.formatted()
    } else {
        endLocal.formatted()
    }

    Text(
        text = "$startText → $endText · ${durationMinutes.minutes.formattedFull()}",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun CustomDurationActions(
    onDismiss: () -> Unit,
    onDone: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End,
    ) {
        TextButton(onClick = onDismiss) {
            Text(stringResource(Res.string.cancel))
        }
        Button(onClick = onDone) {
            Text(stringResource(Res.string.event_duration_done))
        }
    }
}

@Composable
internal fun FormError(text: String) {
    Text(
        modifier = Modifier.padding(top = 4.dp),
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.error,
    )
}

private fun limitDurationValue(
    value: String,
    maxValue: Int,
): String {
    val digits = value.filter(Char::isDigit).take(2)
    return if ((digits.toIntOrNull() ?: 0) > maxValue) {
        maxValue.toString()
    } else {
        digits
    }
}

internal fun customDurationInitialMinutes(
    currentDuration: Duration,
    maxDuration: Duration,
): Int {
    val maxMinutes = maxDuration.inWholeMinutes.toInt()
    return (currentDuration.inWholeMinutes.toInt().takeIf { it > 0 } ?: DefaultDurationMinutes)
        .coerceAtMost(maxMinutes.coerceAtLeast(1))
}

internal fun customDurationMinutes(
    daysText: String,
    hoursText: String,
    minutesText: String,
): Int = (daysText.toIntOrNull() ?: 0) * MinutesPerDay +
    (hoursText.toIntOrNull() ?: 0) * MinutesPerHour +
    (minutesText.toIntOrNull() ?: 0)
