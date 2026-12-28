package epicarchitect.breakbadhabits.screens.habits.details

import epicarchitect.breakbadhabits.app.AppRoute
import kotlin.uuid.Uuid

fun parseHabitDetailsDeepLink(rawHabitId: String?) = rawHabitId
    ?.let { raw ->
        try {
            Uuid.parse(raw)
        } catch (_: Exception) {
            null
        }
    }
    ?.let(AppRoute::HabitDetails)
