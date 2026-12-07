package epicarchitect.breakbadhabits

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.core.view.WindowCompat
import androidx.lifecycle.lifecycleScope
import epicarchitect.breakbadhabits.appupdate.AndroidAppUpdateHandler
import epicarchitect.breakbadhabits.deeplink.MainIntentDeepLinkParser
import epicarchitect.breakbadhabits.infrastructure.DeepLinkChannel
import epicarchitect.breakbadhabits.infrastructure.appUpdateHandler
import epicarchitect.breakbadhabits.infrastructure.premiumStore
import epicarchitect.breakbadhabits.infrastructure.reviewPrompter
import epicarchitect.breakbadhabits.premium.PurchasePlatform
import epicarchitect.breakbadhabits.review.AndroidReviewPrompt
import epicarchitect.breakbadhabits.screens.root.RootScreen
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.isStatusBarContrastEnforced = false
        window.isNavigationBarContrastEnforced = false
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
        }
        protectRecentAppsPreview()

        if (savedInstanceState == null) {
            PurchasePlatform.handlePayIntent(intent)
        }
        handleDeepLink(intent)

        setContent {
            RootScreen()
        }
    }

    override fun onStart() {
        super.onStart()
        lifecycleScope.launch {
            premiumStore.restorePurchases()
        }
    }

    override fun onResume() {
        super.onResume()
        (reviewPrompter as AndroidReviewPrompt).attach(this)
        (appUpdateHandler as AndroidAppUpdateHandler).attach(this)
        (appUpdateHandler as AndroidAppUpdateHandler).handle()
    }

    override fun onPause() {
        (appUpdateHandler as AndroidAppUpdateHandler).detach()
        (reviewPrompter as AndroidReviewPrompt).detach()
        super.onPause()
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
        val deepLinks = MainIntentDeepLinkParser.parse(intent)
        intent.removeExtra(EXTRA_HABIT_ID)
        deepLinks.forEach(DeepLinkChannel::trySend)
    }

    companion object {
        const val EXTRA_HABIT_ID = "habit_id"
    }
}
