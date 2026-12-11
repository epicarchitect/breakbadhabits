package epicarchitect.breakbadhabits.premium

import epicarchitect.breakbadhabits.appupdate.isRuStoreInstalled
import epicarchitect.breakbadhabits.infrastructure.application

actual fun isRuStoreInstalled() = application.isRuStoreInstalled()
