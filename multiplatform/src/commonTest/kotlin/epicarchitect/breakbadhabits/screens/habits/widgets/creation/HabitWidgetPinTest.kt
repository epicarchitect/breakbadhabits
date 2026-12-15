package epicarchitect.breakbadhabits.screens.habits.widgets.creation

import epicarchitect.breakbadhabits.database.HabitWidget
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.uuid.Uuid

class HabitWidgetPinTest {

    private val firstHabitId = Uuid.random()
    private val secondHabitId = Uuid.random()
    private val existingWidgetId = 1
    private val newWidgetId = 2

    @Test
    fun detectsNewWidgetWithMatchingHabitsRegardlessOfOrder() {
        assertTrue(
            hasNewWidgetForHabits(
                widgets = listOf(
                    HabitWidget(
                        id = 0,
                        systemId = newWidgetId,
                        habitIds = listOf(secondHabitId, firstHabitId),
                    ),
                ),
                widgetIdsBeforePin = setOf(existingWidgetId),
                habitIds = listOf(firstHabitId, secondHabitId),
            ),
        )
    }

    @Test
    fun ignoresExistingWidgetWithMatchingHabits() {
        assertFalse(
            hasNewWidgetForHabits(
                widgets = listOf(
                    HabitWidget(
                        id = 0,
                        systemId = existingWidgetId,
                        habitIds = listOf(firstHabitId),
                    ),
                ),
                widgetIdsBeforePin = setOf(existingWidgetId),
                habitIds = listOf(firstHabitId),
            ),
        )
    }

    @Test
    fun ignoresNewWidgetWithDifferentHabits() {
        assertFalse(
            hasNewWidgetForHabits(
                widgets = listOf(
                    HabitWidget(
                        id = 0,
                        systemId = newWidgetId,
                        habitIds = listOf(secondHabitId),
                    ),
                ),
                widgetIdsBeforePin = setOf(existingWidgetId),
                habitIds = listOf(firstHabitId),
            ),
        )
    }
}
