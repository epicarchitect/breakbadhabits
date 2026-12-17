fun normalizeHabitName(raw: String): String {
    val normalized = raw.trim()
    return if (normalized.isEmpty()) "Habit" else normalized
}
