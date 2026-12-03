package epicarchitect.breakbadhabits.database

import androidx.room3.Dao
import androidx.room3.Query
import androidx.room3.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface OfferInfoDao {
    @Query("SELECT * FROM offer_info WHERE id = :id")
    fun get(id: String): Flow<OfferInfo?>

    @Upsert
    suspend fun save(info: OfferInfo)
}
