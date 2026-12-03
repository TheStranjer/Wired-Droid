package zone.thewired.droid.core.protocol.session

import zone.thewired.droid.core.model.Author
import zone.thewired.droid.core.model.Reaction

/** One emoji reaction on a post with the accounts that reacted with it. */
public data class ReactionAccounts(
    /** The reaction: its emoji, image, count and whether it is the reader's. */
    val reaction: Reaction,
    /** The accounts that reacted with it, as the server lists them. */
    val accounts: List<Author>,
)
