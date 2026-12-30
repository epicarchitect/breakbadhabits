package epicarchitect.breakbadhabits.widget.miui

import android.app.AppOpsManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Process
import android.util.Log

private const val MiuiLauncherPackage = "com.miui.home"
private const val MiuiShortcutOp = 10017

// MIUI's hidden MODE_ASK (5): requestPinAppWidget shows the system permission dialog.
private const val MiuiModeAsk = 5

internal fun isMiuiPinningBlocked(context: Context): Boolean = try {
    val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
    val launcherPackage = context.packageManager.resolveActivity(
        homeIntent,
        PackageManager.MATCH_DEFAULT_ONLY,
    )?.activityInfo?.packageName
    if (launcherPackage == MiuiLauncherPackage) {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        val checkOpNoThrow = AppOpsManager::class.java.getMethod(
            "checkOpNoThrow",
            Int::class.javaPrimitiveType,
            Int::class.javaPrimitiveType,
            String::class.java,
        )
        val mode = checkOpNoThrow.invoke(
            appOps,
            MiuiShortcutOp,
            Process.myUid(),
            context.packageName,
        ) as Int
        when (mode) {
            AppOpsManager.MODE_ALLOWED,
            AppOpsManager.MODE_FOREGROUND,
            AppOpsManager.MODE_DEFAULT,
            MiuiModeAsk,
            -> false

            else -> true
        }
    } else {
        false
    }
} catch (exception: Exception) {
    Log.w("HabitsAppWidget", "Failed to check MIUI widget pinning permission", exception)
    true
}
