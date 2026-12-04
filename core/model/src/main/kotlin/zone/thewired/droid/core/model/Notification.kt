package zone.thewired.droid.core.model

import kotlin.time.Instant

/**
 * Something that happened that the signed-in account should hear about.
 */
public data class Notification(
    /** The server's id for the notification. */
    val id: String,
    /** What caused the notification. */
    val type: NotificationType,
    /** When it happened. */
    val createdAt: Instant,
    /** The account that caused it. */
    val account: Author,
    /** The post involved; set for mentions, boosts, favourites, polls, edits, reactions and new posts. */
    val post: Post?,
    /** The reaction involved; set when [type] is [NotificationType.Reaction], null otherwise. */
    val reaction: Reaction?,
    /** Whether the server says the account has seen it; null when the server does not say. */
    val isSeen: Boolean? = null,
)
