package epicarchitect.breakbadhabits.database

import androidx.room3.Dao
import androidx.room3.Query
import androidx.room3.Upsert
import kotlinx.coroutines.flow.Flow
import kotlin.uuid.Uuid

@Dao
interface HabitsDao {
    @Query("SELECT * FROM habits")
    suspend fun all(): List<Habit>

    @Query(
        "SELECT h.id, h.name, h.iconId, (" +
            "SELECT MAX(r.endTime) FROM habit_event_records r WHERE r.habitId = h.id" +
            ") AS lastEventEndTime FROM habits h",
    )
    fun habitsWithLastEvent(): Flow<List<HabitWithLastEvent>>

    @Query("SELECT * FROM habits WHERE id = :id")
    fun habitById(id: Uuid): Flow<Habit?>

    @Upsert
    suspend fun save(habit: Habit)

    @Query("DELETE FROM habits WHERE id = :id")
    suspend fun deleteById(id: Uuid)

    @Query("DELETE FROM habits")
    suspend fun deleteAll()
}
