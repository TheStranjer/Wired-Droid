package zone.thewired.droid.core.model

/**
 * How the signed-in account relates to another account.
 */
public data class Relationship(
    /** The server's id for the other account. */
    val accountId: String,
    /** Whether the signed-in account follows the other account. */
    val isFollowing: Boolean,
    /** Whether the other account follows the signed-in account. */
    val isFollowedBy: Boolean,
    /** Whether a follow request to the other account is waiting for approval. */
    val isRequested: Boolean,
    /** Whether the signed-in account blocks the other account. */
    val isBlocking: Boolean,
    /** Whether the signed-in account mutes the other account. */
    val isMuting: Boolean,
    /** Whether the account blocks the signed-in account, as far as its server has said. */
    val isBlockedBy: Boolean = false,
    /** Whether the account asked to follow the signed-in account and waits for an answer. */
    val isRequestedBy: Boolean = false,
)
