package epicarchitect.breakbadhabits.remoteconfig

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class RemoteConfig(
    @SerialName("ruStoreAppInfo")
    val ruStoreAppInfo: RuStoreAppInfo,
)

@Serializable
data class RuStoreAppInfo(
    @SerialName("versionCode")
    val versionCode: Int,
)
