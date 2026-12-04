package zone.thewired.droid.protocol.activitypub.api.entity

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** The preview card of a status; markup and sizes are ignored. */
@Serializable
internal data class CardEntity(
    /** The linked page. */
    val url: String = "",
    /** The page's title. */
    val title: String = "",
    /** The page's description. */
    val description: String = "",
    /** `link`, `photo`, `video` or `rich`. */
    val type: String = "link",
    /** The preview image, or null. */
    val image: String? = null,
    /** The preview image's description, or null. */
    @SerialName("image_description") val imageDescription: String? = null,
    /** The site's name, or null. */
    @SerialName("provider_name") val providerName: String? = null,
)
