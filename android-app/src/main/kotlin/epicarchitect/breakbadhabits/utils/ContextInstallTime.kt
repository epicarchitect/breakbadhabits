package epicarchitect.breakbadhabits.utils

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import kotlin.time.Instant

fun Context.installTime(): Instant? = try {
    val packageInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        packageManager.getPackageInfo(
            packageName,
            PackageManager.PackageInfoFlags.of(0L)
        )
    } else {
        @Suppress("DEPRECATION")
        packageManager.getPackageInfo(packageName, 0)
    }
    Instant.fromEpochMilliseconds(packageInfo.firstInstallTime)
} catch (_: PackageManager.NameNotFoundException) {
    null
}
