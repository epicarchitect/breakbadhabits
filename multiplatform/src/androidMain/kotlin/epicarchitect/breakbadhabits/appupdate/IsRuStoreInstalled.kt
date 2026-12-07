package epicarchitect.breakbadhabits.appupdate

import android.content.Context
import android.content.pm.PackageManager

private const val RuStorePackage = "ru.vk.store"

fun Context.isRuStoreInstalled() = try {
    packageManager.getPackageInfo(RuStorePackage, 0)
    true
} catch (_: PackageManager.NameNotFoundException) {
    false
}
