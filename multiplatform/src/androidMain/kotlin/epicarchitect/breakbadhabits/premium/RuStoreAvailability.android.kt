package epicarchitect.breakbadhabits.premium

import epicarchitect.breakbadhabits.appupdate.isRuStoreInstalled
import epicarchitect.breakbadhabits.infrastructure.Application

actual fun isRuStoreInstalled() = Application.isRuStoreInstalled()
