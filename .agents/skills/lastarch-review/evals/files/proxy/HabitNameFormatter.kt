fun formatHabitName(raw: String): String = raw.trim().ifEmpty { "Habit" }

class HabitNameFormatter {
    fun format(raw: String): String = formatHabitName(raw)
}
