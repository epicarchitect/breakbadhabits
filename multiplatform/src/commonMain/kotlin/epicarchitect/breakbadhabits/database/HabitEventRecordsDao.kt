package epicarchitect.breakbadhabits.database

import androidx.room3.Dao
import androidx.room3.Query
import androidx.room3.Upsert
import kotlinx.coroutines.flow.Flow
import kotlin.uuid.Uuid

@Dao
interface HabitEventRecordsDao {
    @Query("SELECT * FROM habit_event_records")
    suspend fun records(): List<HabitEventRecord>

    @Query("SELECT count(*) FROM habit_event_records")
    suspend fun count(): Long

    @Query("SELECT * FROM habit_event_records WHERE habitId = :habitId")
    fun recordsByHabitId(habitId: Uuid): Flow<List<HabitEventRecord>>

    @Query("SELECT * FROM habit_event_records WHERE id = :id")
    fun recordById(id: Uuid): Flow<HabitEventRecord?>

    @Upsert
    suspend fun save(record: HabitEventRecord)

    @Query("DELETE FROM habit_event_records WHERE id = :id")
    suspend fun deleteById(id: Uuid)

    @Query("DELETE FROM habit_event_records")
    suspend fun deleteAll()
}
