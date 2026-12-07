@file:Suppress("MagicNumber")

package epicarchitect.breakbadhabits.screens.habits.eventRecords.editing

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.tooling.preview.Preview
import epicarchitect.breakbadhabits.database.Habit
import epicarchitect.breakbadhabits.screens.habits.details.previewHabitState
import epicarchitect.breakbadhabits.uikit.AsyncAction
import epicarchitect.breakbadhabits.uikit.PreviewTheme
import kotlinx.datetime.TimeZone
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.uuid.Uuid

@Preview(widthDp = 360, heightDp = 640, name = "HabitEventRecordSheet")
@Composable
private fun HabitEventRecordSheetPreview() {
    PreviewTheme {
        val now = Clock.System.now()
        val state = remember {
            HabitEventRecordEditingScreenState(
                initialRecord = null,
                habit = Habit(
                    id = Uuid.random(),
                    name = "Smoking",
                    iconId = 0,
                ),
                defaultTimeRange = now..now,
            )
        }
        HabitEventRecordSheetContent(
            state = state,
            timeZone = TimeZone.UTC,
            saveAction = PreviewIdleAsyncAction,
            onDismiss = {},
        )
    }
}

@Preview(widthDp = 360, heightDp = 900, name = "HabitEventRecordSheet editing")
@Composable
private fun HabitEventRecordSheetEditingPreview() {
    PreviewTheme {
        val preview = previewHabitState()
        val record = preview.habitEventRecords.first()
        val state = remember {
            HabitEventRecordEditingScreenState(
                initialRecord = record,
                habit = preview.habit,
                defaultTimeRange = record.startTime..record.endTime,
            ).apply {
                eventCount = 4
            }
        }
        HabitEventRecordSheetContent(
            state = state,
            timeZone = TimeZone.UTC,
            saveAction = PreviewIdleAsyncAction,
            onDismiss = {},
        )
    }
}

@Preview(widthDp = 360, heightDp = 640, name = "HabitEventRecordSheet saving")
@Composable
private fun HabitEventRecordSheetSavingPreview() {
    PreviewTheme {
        val now = Clock.System.now()
        val state = remember {
            HabitEventRecordEditingScreenState(
                initialRecord = null,
                habit = Habit(
                    id = Uuid.random(),
                    name = "Smoking",
                    iconId = 0,
                ),
                defaultTimeRange = now..now,
            )
        }
        HabitEventRecordSheetContent(
            state = state,
            timeZone = TimeZone.UTC,
            saveAction = PreviewRunningAsyncAction,
            onDismiss = {},
        )
    }
}

@Preview(widthDp = 360, heightDp = 640, name = "HabitEventCustomDurationDialog")
@Composable
private fun HabitEventCustomDurationDialogPreview() {
    PreviewTheme {
        val start = Clock.System.now()
        HabitEventCustomDurationDialog(
            start = start,
            currentDuration = 30.minutes,
            timeZone = TimeZone.UTC,
            onDismiss = {},
            onConfirm = {},
        )
    }
}

@Preview(widthDp = 360, heightDp = 640, name = "HabitEventCustomDurationDialog days")
@Composable
private fun HabitEventCustomDurationDialogDaysPreview() {
    PreviewTheme {
        val start = Clock.System.now() - 2.days
        HabitEventCustomDurationDialog(
            start = start,
            currentDuration = 1.days + 2.hours,
            timeZone = TimeZone.UTC,
            onDismiss = {},
            onConfirm = {},
        )
    }
}

private object PreviewIdleAsyncAction : AsyncAction {
    override val isRunning = false
    override fun invoke() = Unit
}

private object PreviewRunningAsyncAction : AsyncAction {
    override val isRunning = true
    override fun invoke() = Unit
}
