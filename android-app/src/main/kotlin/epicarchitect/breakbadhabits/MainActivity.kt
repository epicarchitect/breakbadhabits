package epicarchitect.breakbadhabits

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.lifecycle.lifecycleScope
import epicarchitect.breakbadhabits.appupdate.AndroidAppUpdateHandler
import epicarchitect.breakbadhabits.infrastructure.AppUpdateHandler
import epicarchitect.breakbadhabits.infrastructure.AppWidgetManager
import epicarchitect.breakbadhabits.infrastructure.DeepLinkChannel
import epicarchitect.breakbadhabits.infrastructure.NotificationManager
import epicarchitect.breakbadhabits.infrastructure.PremiumStore
import epicarchitect.breakbadhabits.infrastructure.ReviewPrompter
import epicarchitect.breakbadhabits.notifications.AndroidNotificationManager
import epicarchitect.breakbadhabits.premium.PurchasePlatform
import epicarchitect.breakbadhabits.review.AndroidReviewPrompt
import epicarchitect.breakbadhabits.screens.habits.details.parseHabitDetailsDeepLink
import epicarchitect.breakbadhabits.screens.root.RootScreen
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        applyAppWindowChrome()
        protectRecentAppsPreview()
        (NotificationManager as AndroidNotificationManager).attach(this)

        if (savedInstanceState == null) {
            PurchasePlatform.handlePayIntent(intent)
            handleDeepLink(intent)
        }

        setContent {
            RootScreen()
        }
    }

    override fun onStart() {
        super.onStart()
        lifecycleScope.launch {
            PremiumStore.restorePurchases()
        }
    }

    override fun onResume() {
        super.onResume()
        (ReviewPrompter as AndroidReviewPrompt).attach(this)
        (AppUpdateHandler as AndroidAppUpdateHandler).attach(this)
        (AppUpdateHandler as AndroidAppUpdateHandler).handle()
        AppWidgetManager.refresh()
        (NotificationManager as AndroidNotificationManager).refresh()
    }

    override fun onPause() {
        (AppUpdateHandler as AndroidAppUpdateHandler).detach()
        (ReviewPrompter as AndroidReviewPrompt).detach()
        super.onPause()
    }

    override fun onDestroy() {
        (NotificationManager as AndroidNotificationManager).detach()
        super.onDestroy()
    }

    private fun protectRecentAppsPreview() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            setRecentsScreenshotEnabled(false)
        } else {
            window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        PurchasePlatform.handlePayIntent(intent)
        handleDeepLink(intent)
    }

    private fun handleDeepLink(intent: Intent) {
        parseHabitDetailsDeepLink(intent.getStringExtra(ExtraHabitId))
            ?.let(DeepLinkChannel::trySend)
        intent.removeExtra(ExtraHabitId)
    }

    companion object {
        const val ExtraHabitId = "habit_id"
    }
}
