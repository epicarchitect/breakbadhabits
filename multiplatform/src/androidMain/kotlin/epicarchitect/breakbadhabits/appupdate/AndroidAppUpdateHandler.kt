package epicarchitect.breakbadhabits.appupdate

import androidx.activity.ComponentActivity

interface AndroidAppUpdateHandler : AppUpdateHandler {
    fun attach(activity: ComponentActivity)
    fun detach()
    fun handle()
}
