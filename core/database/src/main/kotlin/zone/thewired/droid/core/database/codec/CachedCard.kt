package zone.thewired.droid.core.database.codec

import kotlinx.serialization.Serializable

/** The cached form of a link preview card. */
@Serializable
internal data class CachedCard(
    /** The address of the linked page. */
    val url: String,
    /** The page's title. */
    val title: String,
    /** The page's description. */
    val description: String,
    /** The preview image's address, or null. */
    val imageUrl: String?,
    /** The preview image's description, or null. */
    val imageDescription: String?,
    /** The site's name, or null. */
    val providerName: String?,
    /** The card kind's enum name. */
    val kind: String,
)
