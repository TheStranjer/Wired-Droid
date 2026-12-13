package zone.thewired.droid.protocol.activitypub.admin.pleroma

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** A frontend as the admin API lists it. */
@Serializable
internal data class FrontendEntity(
    /** Its name. */
    val name: String,
    /** Its source repository. */
    val git: String? = null,
    /** Its default version. */
    val ref: String? = null,
    /** Whether it is installed. */
    @SerialName("installed") val isInstalled: Boolean = false,
    /** The installed versions. */
    @SerialName("installed_refs") val installedRefs: List<String> = emptyList(),
)
