@file:Suppress("MagicNumber")

package epicarchitect.breakbadhabits.screens.habits.editing

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.tooling.preview.Preview
import epicarchitect.breakbadhabits.database.Habit
import epicarchitect.breakbadhabits.uikit.AsyncAction
import epicarchitect.breakbadhabits.uikit.PreviewTheme
import kotlinx.collections.immutable.persistentListOf
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.uuid.Uuid

@Preview(widthDp = 360, heightDp = 800, name = "HabitEditingScreen create")
@Composable
private fun HabitEditingScreenCreatePreview() {
    PreviewTheme {
        val state = remember {
            HabitEditingScreenState(initialHabit = null)
        }
        HabitEditingScreenContent(
            state = state,
            isNew = true,
            saveAction = PreviewIdleHabitEditingSaveAction,
            onBack = {},
            onDelete = {},
        )
    }
}

@Preview(widthDp = 360, heightDp = 800, name = "HabitEditingScreen create with event")
@Composable
private fun HabitEditingScreenCreateEventPreview() {
    PreviewTheme {
        val state = remember {
            HabitEditingScreenState(initialHabit = null).apply {
                habitName = "Smoking"
                lastEventDate = LocalDate(2026, 11, 28)
                lastEventTime = LocalTime(16, 16)
            }
        }
        HabitEditingScreenContent(
            state = state,
            isNew = true,
            saveAction = PreviewIdleHabitEditingSaveAction,
            onBack = {},
            onDelete = {},
        )
    }
}

@Preview(widthDp = 360, heightDp = 800, name = "HabitEditingScreen edit")
@Composable
private fun HabitEditingScreenEditPreview() {
    PreviewTheme {
        val state = remember {
            HabitEditingScreenState(
                initialHabit = Habit(
                    id = Uuid.random(),
                    name = "Smoking",
                    iconId = 0,
                ),
            )
        }
        HabitEditingScreenContent(
            state = state,
            isNew = false,
            saveAction = PreviewIdleHabitEditingSaveAction,
            onBack = {},
            onDelete = {},
        )
    }
}

@Preview(widthDp = 360, heightDp = 750, name = "HabitTemplatesDialog")
@Composable
private fun HabitTemplatesDialogPreview() {
    PreviewTheme {
        HabitTemplatesDialog(
            templates = persistentListOf(
                HabitTemplate(0, "Smoking"),
                HabitTemplate(23, "Energy drinks"),
                HabitTemplate(25, "Scrolling"),
                HabitTemplate(12, "Sweets"),
            ),
            onDismiss = {},
            onApply = {},
        )
    }
}

@Preview(widthDp = 360, heightDp = 750, name = "HabitIconPickerDialog")
@Composable
private fun HabitIconPickerDialogPreview() {
    PreviewTheme {
        HabitIconPickerDialog(
            selectedIconId = 0,
            onDismiss = {},
            onSelect = {},
        )
    }
}

private object PreviewIdleHabitEditingSaveAction : AsyncAction {
    override val isRunning = false
    override fun invoke() = Unit
}
