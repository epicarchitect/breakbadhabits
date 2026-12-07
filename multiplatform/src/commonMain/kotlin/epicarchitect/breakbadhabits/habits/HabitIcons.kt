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
    const val DefaultIconId = -1

    val items = persistentListOf(
        HabitIcon(id = -1, imageVector = Icons.Filled.Block),
        HabitIcon(id = 0, imageVector = Icons.Filled.SmokingRooms),
        HabitIcon(id = 1, imageVector = Icons.Filled.PhoneAndroid),
        HabitIcon(id = 2, imageVector = Icons.Filled.LocalPizza),
        HabitIcon(id = 3, imageVector = Icons.Filled.ShoppingBag),
        HabitIcon(id = 4, imageVector = Icons.Filled.Bedtime),
        HabitIcon(id = 5, imageVector = Icons.Filled.DinnerDining),
        HabitIcon(id = 6, imageVector = Icons.Filled.WineBar),
        HabitIcon(id = 7, imageVector = Icons.Filled.LaptopChromebook),
        HabitIcon(id = 8, imageVector = Icons.Filled.Coffee),
        HabitIcon(id = 9, imageVector = Icons.AutoMirrored.Filled.Message),
        HabitIcon(id = 10, imageVector = Icons.Filled.Work),
        HabitIcon(id = 11, imageVector = Icons.Filled.NoAdultContent),
        HabitIcon(id = 12, imageVector = Icons.Filled.Cake),
        HabitIcon(id = 13, imageVector = Icons.Filled.OndemandVideo),
        HabitIcon(id = 14, imageVector = Icons.Filled.Casino),
        HabitIcon(id = 15, imageVector = Icons.Filled.LocalDrink),
        HabitIcon(id = 16, imageVector = Icons.Filled.Tv),
        HabitIcon(id = 17, imageVector = Icons.Filled.Cookie),
        HabitIcon(id = 18, imageVector = Icons.Filled.CreditCard),
        HabitIcon(id = 19, imageVector = Icons.Filled.FrontHand),
        HabitIcon(id = 20, imageVector = Icons.Filled.VideogameAsset),
        HabitIcon(id = 21, imageVector = Icons.Filled.Wifi),
        HabitIcon(id = 22, imageVector = Icons.Filled.RecordVoiceOver),
        HabitIcon(id = 23, imageVector = Icons.Filled.Bolt),
        HabitIcon(id = 24, imageVector = Icons.Filled.Nightlife),
        HabitIcon(id = 25, imageVector = Icons.Filled.Swipe),
        HabitIcon(id = 26, imageVector = Icons.Filled.Fastfood),
        HabitIcon(id = 27, imageVector = Icons.Filled.Grass),
        HabitIcon(id = 28, imageVector = Icons.Filled.Snooze),
    )

    fun getById(id: Int) = items.firstOrNull { it.id == id } ?: items.first()
}
