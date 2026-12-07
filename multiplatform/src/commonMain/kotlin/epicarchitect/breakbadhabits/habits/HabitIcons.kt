package epicarchitect.breakbadhabits.habits

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Message
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Coffee
import androidx.compose.material.icons.filled.Cookie
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.DinnerDining
import androidx.compose.material.icons.filled.Fastfood
import androidx.compose.material.icons.filled.FrontHand
import androidx.compose.material.icons.filled.Grass
import androidx.compose.material.icons.filled.LaptopChromebook
import androidx.compose.material.icons.filled.LocalDrink
import androidx.compose.material.icons.filled.LocalPizza
import androidx.compose.material.icons.filled.Nightlife
import androidx.compose.material.icons.filled.NoAdultContent
import androidx.compose.material.icons.filled.OndemandVideo
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.SmokingRooms
import androidx.compose.material.icons.filled.Snooze
import androidx.compose.material.icons.filled.Swipe
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.VideogameAsset
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WineBar
import androidx.compose.material.icons.filled.Work
import kotlinx.collections.immutable.persistentListOf

object HabitIcons {
    const val DEFAULT_ICON_ID = -1

    val items = persistentListOf(
        HabitIcon(-1, Icons.Filled.Block),
        HabitIcon(0, Icons.Filled.SmokingRooms),
        HabitIcon(1, Icons.Filled.PhoneAndroid),
        HabitIcon(2, Icons.Filled.LocalPizza),
        HabitIcon(3, Icons.Filled.ShoppingBag),
        HabitIcon(4, Icons.Filled.Bedtime),
        HabitIcon(5, Icons.Filled.DinnerDining),
        HabitIcon(6, Icons.Filled.WineBar),
        HabitIcon(7, Icons.Filled.LaptopChromebook),
        HabitIcon(8, Icons.Filled.Coffee),
        HabitIcon(9, Icons.AutoMirrored.Filled.Message),
        HabitIcon(10, Icons.Filled.Work),
        HabitIcon(11, Icons.Filled.NoAdultContent),
        HabitIcon(12, Icons.Filled.Cake),
        HabitIcon(13, Icons.Filled.OndemandVideo),
        HabitIcon(14, Icons.Filled.Casino),
        HabitIcon(15, Icons.Filled.LocalDrink),
        HabitIcon(16, Icons.Filled.Tv),
        HabitIcon(17, Icons.Filled.Cookie),
        HabitIcon(18, Icons.Filled.CreditCard),
        HabitIcon(19, Icons.Filled.FrontHand),
        HabitIcon(20, Icons.Filled.VideogameAsset),
        HabitIcon(21, Icons.Filled.Wifi),
        HabitIcon(22, Icons.Filled.RecordVoiceOver),
        HabitIcon(23, Icons.Filled.Bolt),
        HabitIcon(24, Icons.Filled.Nightlife),
        HabitIcon(25, Icons.Filled.Swipe),
        HabitIcon(26, Icons.Filled.Fastfood),
        HabitIcon(27, Icons.Filled.Grass),
        HabitIcon(28, Icons.Filled.Snooze),
    )

    fun getById(id: Int) = items.firstOrNull { it.id == id } ?: items.first()
}
