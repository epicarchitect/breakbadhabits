package epicarchitect.breakbadhabits.export

import epicarchitect.breakbadhabits.habits.HabitsRules
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.uuid.Uuid

class BackupCodecTest {

    private val habitId = Uuid.random()
    private val eventId = Uuid.random()

    @Test
    fun roundTripPreservesBackupData() {
        val backup = validBackup()

        val decoded = assertIs<BackupResult.Ready>(
            decodeBackup(
                text = BackupJson.encodeToString(backup),
                fileName = "",
            ),
        )

        assertEquals(expected = backup, actual = decoded.backup)
    }

    @Test
    fun legacySettingsInBackupAreIgnored() {
        val json = BackupJson.encodeToString(validBackup()).replace(
            oldValue = """"data": {""",
            newValue = """"data": {
    "settings": {
      "habitOrder": [
        "$habitId"
      ]
    },""",
        )

        assertIs<BackupResult.Ready>(decodeBackup(text = json, fileName = ""))
    }

    @Test
    fun newerFormatVersionIsRejected() {
        val backup = validBackup().copy(formatVersion = BackupFormatVersion + 1)

        val result = decodeBackup(text = BackupJson.encodeToString(backup), fileName = "")

        val failed = assertIs<BackupResult.Failed>(result)
        assertEquals(expected = BackupFailure.NewerVersion, actual = failed.failure)
    }

    @Test
    fun wrongFormatIsRejected() {
        val backup = validBackup().copy(format = "other.format")

        val result = decodeBackup(text = BackupJson.encodeToString(backup), fileName = "")

        val failed = assertIs<BackupResult.Failed>(result)
        assertEquals(expected = BackupFailure.InvalidFile, actual = failed.failure)
    }

    @Test
    fun missingVersionIsRejected() {
        val backup = validBackup()
        val json = BackupJson.encodeToString(backup)
            .replace(oldValue = "\"formatVersion\": $BackupFormatVersion,", newValue = "")

        val result = decodeBackup(text = json, fileName = "")

        val failed = assertIs<BackupResult.Failed>(result)
        assertEquals(expected = BackupFailure.InvalidFile, actual = failed.failure)
    }

    @Test
    fun duplicateHabitIdsAreRejected() {
        val backup = validBackup()
        val duplicate = backup.data.habits.single()
        val invalid = backup.copy(
            data = backup.data.copy(habits = listOf(duplicate, duplicate)),
        )

        val result = decodeBackup(text = BackupJson.encodeToString(invalid), fileName = "")

        val failed = assertIs<BackupResult.Failed>(result)
        assertEquals(expected = BackupFailure.InvalidFile, actual = failed.failure)
    }

    @Test
    fun eventWithoutHabitIsRejected() {
        val backup = validBackup()
        val invalid = backup.copy(
            data = backup.data.copy(
                events = listOf(
                    backup.data.events.single().copy(
                        habitId = Uuid.random().toString(),
                    ),
                ),
            ),
        )

        val result = decodeBackup(text = BackupJson.encodeToString(invalid), fileName = "")

        val failed = assertIs<BackupResult.Failed>(result)
        assertEquals(expected = BackupFailure.InvalidFile, actual = failed.failure)
    }

    @Test
    fun eventWithEndBeforeStartIsRejected() {
        val backup = validBackup()
        val invalid = backup.copy(
            data = backup.data.copy(
                events = listOf(
                    backup.data.events.single().copy(
                        startTime = 200,
                        endTime = 100,
                    ),
                ),
            ),
        )

        val result = decodeBackup(text = BackupJson.encodeToString(invalid), fileName = "")

        val failed = assertIs<BackupResult.Failed>(result)
        assertEquals(expected = BackupFailure.InvalidFile, actual = failed.failure)
    }

    @Test
    fun unknownFieldsAreIgnored() {
        val json = BackupJson.encodeToString(validBackup())
            .replace(
                oldValue = """"format": "$BackupFormat",""",
                newValue = listOf(
                    """"format": "$BackupFormat",""",
                    """  "futureField": true,""",
                ).joinToString("\n"),
            )

        assertIs<BackupResult.Ready>(decodeBackup(text = json, fileName = ""))
    }

    @Test
    fun backupContainsFormatVersionAndDiscriminator() {
        val json = BackupJson.encodeToString(validBackup())

        assertTrue(json.contains(""""format": "$BackupFormat""""))
        assertTrue(json.contains("\"formatVersion\": $BackupFormatVersion"))
        assertFalse(json.contains("\"settings\""))
    }

    @Test
    fun fileNameIsKeptForDisplay() {
        val result = assertIs<BackupResult.Ready>(
            decodeBackup(text = BackupJson.encodeToString(validBackup()), fileName = "my-backup.json"),
        )

        assertEquals(expected = "my-backup.json", actual = result.fileName)
    }

    @Test
    fun oversizedHabitNameAndCommentAreTruncated() {
        val backup = validBackup()
        val longName = "n".repeat(HabitsRules.MaxHabitNameLength + 10)
        val longComment = "c".repeat(HabitsRules.MaxEventCommentLength + 10)
        val oversized = backup.copy(
            data = backup.data.copy(
                habits = backup.data.habits.map { it.copy(name = longName) },
                events = backup.data.events.map { it.copy(comment = longComment) },
            ),
        )

        val result = assertIs<BackupResult.Ready>(
            decodeBackup(
                text = BackupJson.encodeToString(oversized),
                fileName = "",
            ),
        )

        assertEquals(
            expected = HabitsRules.MaxHabitNameLength,
            actual = result.backup.data.habits.single().name.length,
        )
        assertEquals(
            expected = HabitsRules.MaxEventCommentLength,
            actual = result.backup.data.events.single().comment.length,
        )
    }

    @Test
    fun exportDateUsesTimeZoneFromBackup() {
        val text = assertNotNull(
            backupExportDateText(exportedAt = 1_764_150_000, timeZoneId = "Europe/Moscow"),
        )

        assertTrue(text.contains("26"))
        assertTrue(text.contains("12:40"))
        assertNull(backupExportDateText(exportedAt = 0, timeZoneId = "Europe/Moscow"))
    }

    private fun validBackup() = BackupFile(
        format = BackupFormat,
        formatVersion = BackupFormatVersion,
        appVersion = "5.0.0 (87)",
        exportedAt = 1_700_000_000,
        timeZone = "Europe/Moscow",
        data = BackupData(
            habits = listOf(
                BackupHabit(
                    id = habitId.toString(),
                    name = "Habit",
                    iconId = 3,
                ),
            ),
            events = listOf(
                BackupEvent(
                    id = eventId.toString(),
                    habitId = habitId.toString(),
                    startTime = 1_700_000_000,
                    endTime = 1_700_003_600,
                    eventCount = 2,
                    comment = "Comment",
                ),
            ),
        ),
    )
}
