package zone.thewired.droid.core.data.listens

import kotlinx.coroutines.flow.Flow
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.Scrobble

/** The latest listens that post lists show: only while the reader shows listens, and only recent enough ones. */
public interface ShownListens {
    /**
     * The listens to show for [account], by author id: empty while the reader hides listens, and without those
     * older than the reader's maximum age at the moment of each emission.
     */
    public fun shown(account: AccountKey): Flow<Map<String, Scrobble>>

    /**
     * Asks for the latest listen of the author [authorId], seen as [account]; does nothing while listens are
     * hidden.
     */
    public fun request(
        account: AccountKey,
        authorId: String,
    )
}
