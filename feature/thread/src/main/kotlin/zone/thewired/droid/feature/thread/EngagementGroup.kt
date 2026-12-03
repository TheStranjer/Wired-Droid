package zone.thewired.droid.feature.thread

import zone.thewired.droid.core.model.Author
import zone.thewired.droid.core.model.Reaction

/** Accounts shown together: all of them for favourites, boosts and quotes, or those of one emoji for reactions. */
public data class EngagementGroup(
    /** The reaction the accounts share, or null when the list is not of reactions. */
    val reaction: Reaction?,
    /** The accounts, in the server's order. */
    val accounts: List<Author>,
)
