package zone.thewired.droid.protocol.activitypub.api.entity

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** A listen as the scrobble endpoints answer it. */
@Serializable
internal data class ScrobbleEntity(
    /** The listen's id. */
    val id: String,
    /** The account that listened. */
    val account: AccountEntity,
    /** The title; may be empty. */
    val title: String = "",
    /** The artist, or null. */
    val artist: String? = null,
    /** The album, or null. */
    val album: String? = null,
    /** The length, or null. The server may send seconds or milliseconds; the mapping normalises it to milliseconds. */
    val length: Long? = null,
    /** The link, in the snake-case spelling. */
    @SerialName("external_link") val externalLink: String? = null,
    /** The link, in the camel-case spelling some servers send instead. */
    @SerialName("externalLink") val externalLinkCamel: String? = null,
    /** When it was posted, as an ISO 8601 time. */
    @SerialName("created_at") val createdAt: String = "",
    /** The app it was played in, or null; only Wired sends it. */
    val source: String? = null,
)
