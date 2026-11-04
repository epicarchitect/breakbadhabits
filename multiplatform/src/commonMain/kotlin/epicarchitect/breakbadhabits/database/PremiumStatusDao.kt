package epicarchitect.breakbadhabits.database

import androidx.room3.Dao
import androidx.room3.Query
import androidx.room3.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface PremiumStatusDao {
    @Query("SELECT * FROM premium_status WHERE id = 0")
    fun get(): Flow<PremiumStatus?>

    @Upsert
    suspend fun save(status: PremiumStatus)

    @Query("DELETE FROM premium_status")
    suspend fun clear()
}
