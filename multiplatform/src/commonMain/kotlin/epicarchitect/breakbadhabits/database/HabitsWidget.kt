package epicarchitect.breakbadhabits.database

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.PrimaryKey
import kotlin.uuid.Uuid

@Entity(tableName = "habits_widgets")
data class HabitsWidget(
    @PrimaryKey
    @ColumnInfo("systemId")
    val systemId: Int,
    @ColumnInfo("habitIds")
    val habitIds: List<Uuid>,
)
