package epicarchitect.breakbadhabits.screens.habits.details

import epicarchitect.breakbadhabits.screens.root.RootRoute
import kotlin.uuid.Uuid

fun parseHabitDetailsDeepLink(rawHabitId: String?) = rawHabitId
    ?.let { raw ->
        try {
            Uuid.parse(raw)
        } catch (_: IllegalArgumentException) {
            null
        }
    }
    ?.let(RootRoute::HabitDetails)
