package epicarchitect.breakbadhabits.export

import epicarchitect.breakbadhabits.habits.HabitsRules
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.uuid.Uuid

private val BackupJson = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
    prettyPrint = true
}

internal fun encodeBackup(backup: BackupFile) = BackupJson.encodeToString(backup)

internal fun decodeBackup(
    text: String,
    fileName: String,
): BackupResult {
    val normalized = text.removePrefix("\uFEFF").trim()
    return if (normalized.isEmpty() || normalized.length > MAX_BACKUP_BYTES) {
        BackupResult.Failed(BackupFailure.InvalidFile)
    } else {
        decodeBackupSafely(normalized, fileName)
    }
}

private fun decodeBackupSafely(
    normalized: String,
    fileName: String,
): BackupResult = try {
    decodeBackupRoot(normalized, fileName)
} catch (_: SerializationException) {
    BackupResult.Failed(BackupFailure.InvalidFile)
} catch (_: IllegalArgumentException) {
    BackupResult.Failed(BackupFailure.InvalidFile)
} catch (_: IllegalStateException) {
    BackupResult.Failed(BackupFailure.InvalidFile)
}

private fun decodeBackupRoot(
    normalized: String,
    fileName: String,
): BackupResult {
    val root = BackupJson.parseToJsonElement(normalized).jsonObject
    val format = root["format"]?.jsonPrimitive?.contentOrNull
    val version = root["formatVersion"]?.jsonPrimitive?.intOrNull

    return when {
        format != BACKUP_FORMAT -> BackupResult.Failed(BackupFailure.InvalidFile)

        version == null -> BackupResult.Failed(BackupFailure.InvalidFile)

        version < 1 -> BackupResult.Failed(BackupFailure.InvalidFile)

        version > BACKUP_FORMAT_VERSION -> BackupResult.Failed(BackupFailure.NewerVersion)

        version < BACKUP_FORMAT_VERSION -> BackupResult.Failed(BackupFailure.InvalidFile)

        else -> {
            val backup = BackupJson.decodeFromJsonElement<BackupFile>(root)
                .truncatedToRules()
            if (backup.isValid()) {
                BackupResult.Ready(backup, fileName)
            } else {
                BackupResult.Failed(BackupFailure.InvalidFile)
            }
        }
    }
}

private fun BackupFile.truncatedToRules() = copy(
    data = data.copy(
        habits = data.habits.map { habit ->
            habit.copy(
                name = habit.name.take(HabitsRules.MAX_HABIT_NAME_LENGTH),
            )
        },
        events = data.events.map { event ->
            event.copy(
                comment = event.comment.take(HabitsRules.MAX_EVENT_COMMENT_LENGTH),
            )
        },
    ),
)

private fun BackupFile.isValid(): Boolean {
    if (format != BACKUP_FORMAT || formatVersion != BACKUP_FORMAT_VERSION) return false

    val habitIds = mutableSetOf<Uuid>()
    val invalidHabit = data.habits.any { habit ->
        val habitId = parseUuid(habit.id)
        habit.name.isBlank() || habitId == null || !habitIds.add(habitId)
    }
    val eventIds = mutableSetOf<Uuid>()
    val invalidEvent = data.events.any { event ->
        val eventId = parseUuid(event.id)
        val habitId = parseUuid(event.habitId)
        eventId == null ||
            habitId == null ||
            !eventIds.add(eventId) ||
            habitId !in habitIds ||
            event.endTime < event.startTime ||
            event.eventCount !in 1..HabitsRules.MAX_EVENT_COUNT
    }
    return !invalidHabit && !invalidEvent
}

private fun parseUuid(value: String): Uuid? = try {
    Uuid.parse(value)
} catch (_: IllegalArgumentException) {
    null
}
