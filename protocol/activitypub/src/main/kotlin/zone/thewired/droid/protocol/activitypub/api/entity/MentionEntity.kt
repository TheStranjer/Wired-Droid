package zone.thewired.droid.protocol.activitypub.api.entity

import kotlinx.serialization.Serializable

/** An account mentioned in a status. */
@Serializable
internal data class MentionEntity(
    /** The mentioned account's identifier. */
    val id: String,
    /** The local part of its handle. */
    val username: String,
    /** Its handle, as in [AccountEntity.acct]. */
    val acct: String,
    /** The URL of its profile page. */
    val url: String = "",
)
