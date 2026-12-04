package zone.thewired.droid.core.data.timeline

import androidx.paging.PagingData
import kotlinx.coroutines.flow.Flow
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page

/** Keeps the timelines an account has read, so they show at once and without a network. */
public interface TimelineCache {
    /**
     * The posts of [timeline] read as [account]: the saved ones at once, then what [fetch] brings from the server,
     * saved for next time. [fetch] gets the cursor of the page to load, or null for the newest.
     */
    public fun pages(
        account: AccountKey,
        timeline: String,
        fetch: suspend (Cursor?) -> Outcome<Page<Post>>,
    ): Flow<PagingData<Post>>

    /** Forgets the post whose timeline key is [postKey] in every saved timeline of [account]. */
    public suspend fun forget(
        account: AccountKey,
        postKey: String,
    )

    /** Forgets every saved timeline of [account]. */
    public suspend fun forgetAccount(account: AccountKey)
}
