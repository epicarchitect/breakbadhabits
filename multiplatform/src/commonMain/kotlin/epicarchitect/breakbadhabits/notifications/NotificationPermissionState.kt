package epicarchitect.breakbadhabits.notifications

import kotlinx.coroutines.flow.MutableStateFlow

// Swift cannot construct MutableStateFlow, so iOS creates its state flow through this factory.
fun <T> createMutableStateFlow(value: T): MutableStateFlow<T> = MutableStateFlow(value)
