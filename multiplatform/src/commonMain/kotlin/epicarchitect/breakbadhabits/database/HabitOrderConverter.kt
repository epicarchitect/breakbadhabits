package epicarchitect.breakbadhabits.database

import androidx.room3.ColumnTypeConverter
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

class HabitOrderConverter {
    private val json = Json { ignoreUnknownKeys = true }

    @ColumnTypeConverter
    fun fromHabitOrder(value: List<String>) = json.encodeToString(value)

    @ColumnTypeConverter
    fun toHabitOrder(value: String) = try {
        json.decodeFromString<List<String>>(value)
    } catch (_: SerializationException) {
        emptyList()
    }
}
