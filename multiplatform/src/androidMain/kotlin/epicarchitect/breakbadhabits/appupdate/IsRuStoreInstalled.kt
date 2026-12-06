package epicarchitect.breakbadhabits.appupdate

import android.content.Context
import android.content.pm.PackageManager

private const val RUSTORE_PACKAGE = "ru.vk.store"

fun Context.isRuStoreInstalled() =
    try {
        packageManager.getPackageInfo(RUSTORE_PACKAGE, 0)
        true
    } catch (_: PackageManager.NameNotFoundException) {
        false
    }
