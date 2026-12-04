package zone.thewired.droid.core.database.codec

import kotlinx.serialization.Serializable

/** The cached form of an author. */
@Serializable
internal data class CachedAuthor(
    /** The server's id for the account. */
    val id: String,
    /** The account's handle. */
    val handle: CachedHandle,
    /** The name to show. */
    val displayName: String,
    /** The URL of the avatar, or null. */
    val avatarUrl: String?,
    /** The custom emoji of the display name. */
    val emojis: List<CachedEmoji>,
    /** Whether the account is automated. */
    val isBot: Boolean,
    /** Whether the account approves followers by hand. */
    val isLocked: Boolean,
)
