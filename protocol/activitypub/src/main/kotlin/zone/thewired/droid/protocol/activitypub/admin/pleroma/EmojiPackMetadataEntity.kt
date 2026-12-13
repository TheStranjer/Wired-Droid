package zone.thewired.droid.protocol.activitypub.admin.pleroma

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** A pack's metadata as the emoji API answers it. */
@Serializable
internal data class EmojiPackMetadataEntity(
    /** What the pack is. */
    val description: String? = null,
    /** Its license. */
    val license: String? = null,
    /** Where it comes from. */
    val homepage: String? = null,
    /** Its fallback archive. */
    @SerialName("fallback-src") val fallbackSource: String? = null,
    /** Whether other servers may download its files. */
    @SerialName("share-files") val isShared: Boolean = false,
    /** Whether it can be downloaded at all. */
    @SerialName("can-download") val isDownloadable: Boolean = false,
)
