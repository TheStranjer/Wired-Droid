package zone.thewired.droid.protocol.activitypub.admin.pleroma

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** One pack as the emoji API answers it. */
@Serializable
internal data class EmojiPackEntity(
    /** The pack's metadata. */
    val pack: EmojiPackMetadataEntity = EmojiPackMetadataEntity(),
    /** One page of its emoji: shortcode to file name. */
    val files: Map<String, String> = emptyMap(),
    /** How many emoji it holds in all. */
    @SerialName("files_count") val filesCount: Int = 0,
)
