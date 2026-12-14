package epicarchitect.breakbadhabits.appupdate

import android.content.Context

private const val RuStorePackage = "ru.vk.store"

fun Context.isRuStoreInstalled() = try {
    packageManager.getPackageInfo(RuStorePackage, 0)
    true
} catch (_: Exception) {
    false
}
