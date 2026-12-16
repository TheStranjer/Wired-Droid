package zone.thewired.droid.core.ui.account

import zone.thewired.droid.core.model.CustomEmoji
import zone.thewired.droid.core.ui.emoji.EmojiChoice

/**
 * The emoji the active account can pick from, beyond the standard ones: the server's [custom] emoji, the [remote]
 * ones of other instances, the [recent] picks (newest first), and [onUsed], which remembers a pick.
 */
public data class EmojiShelf(
    /** The server's custom emoji. */
    public val custom: List<CustomEmoji> = emptyList(),
    /** The custom emoji of other instances, each with its domain; offered only where reactions allow them. */
    public val remote: List<CustomEmoji> = emptyList(),
    /** The emoji picked lately, newest first. */
    public val recent: List<EmojiChoice> = emptyList(),
    /** Remembers that this emoji was picked. */
    public val onUsed: (EmojiChoice) -> Unit = {},
)
