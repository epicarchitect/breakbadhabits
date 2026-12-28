package epicarchitect.breakbadhabits.database

import androidx.room3.Dao
import androidx.room3.Query
import androidx.room3.Upsert
import kotlinx.coroutines.flow.Flow
import kotlin.uuid.Uuid

@Dao
interface HabitsWidgetDao {
    @Query("SELECT * FROM habits_widgets")
    fun habitsWidgets(): Flow<List<HabitsWidget>>

    @Query("SELECT * FROM habits_widgets WHERE systemId = :systemId")
    suspend fun widgetBySystemId(systemId: Int): HabitsWidget?

    @Upsert
    suspend fun save(widget: HabitsWidget)

    @Query("DELETE FROM habits_widgets WHERE systemId = :systemId")
    suspend fun deleteBySystemId(systemId: Int)

    @Query("DELETE FROM habits_widgets")
    suspend fun deleteAll()
}

suspend fun HabitsWidgetDao.saveWidget(
    systemId: Int,
    habitIds: List<Uuid>,
) {
    val existingWidget = widgetBySystemId(systemId)
    save(
        HabitsWidget(
            systemId = systemId,
            habitIds = habitIds,
            id = existingWidget?.id ?: 0,
        ),
    )
}
