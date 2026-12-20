package epicarchitect.breakbadhabits.database

import androidx.room3.ColumnTypeConverter
import kotlinx.serialization.json.Json

class HabitOrderConverter {
    @ColumnTypeConverter
    fun fromHabitOrder(value: List<String>) = Json.encodeToString(value)

    @ColumnTypeConverter
    fun toHabitOrder(value: String) = Json.decodeFromString<List<String>>(value)
}
