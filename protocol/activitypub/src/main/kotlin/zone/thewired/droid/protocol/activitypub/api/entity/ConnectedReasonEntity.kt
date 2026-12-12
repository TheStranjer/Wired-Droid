package zone.thewired.droid.protocol.activitypub.api.entity

import kotlinx.serialization.Serializable

/** One reason the Connected timeline picked a status, as the server sends it. */
@Serializable
internal data class ConnectedReasonEntity(
    /** What kind of reason it is, such as `social_proof`; unknown kinds are ignored. */
    val kind: String = "",
    /** How many followed accounts engaged, for `social_proof`. */
    val count: Int? = null,
    /** The tag, for `tag`. */
    val tag: String? = null,
    /** The server it trends on, for `trending`; null means the reader's own. */
    val domain: String? = null,
)
