package zone.thewired.droid

import androidx.paging.PagingData
import kotlinx.coroutines.flow.Flow
import zone.thewired.droid.core.data.paging.sessionPager
import zone.thewired.droid.core.data.timeline.TimelineCache
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page

/** Fakes of what the timeline reads, kept apart from [TestDoubles] to keep that file short. */
internal object TimelineTestDoubles {
    /** A timeline cache that saves nothing: it pages straight from the server and records what it was told. */
    class PassThroughTimelineCache : TimelineCache {
        /** What the cache was asked, in order. */
        val calls: MutableList<String> = mutableListOf()

        override fun pages(
            account: AccountKey,
            timeline: String,
            fetch: suspend (Cursor?) -> Outcome<Page<Post>>,
        ): Flow<PagingData<Post>> {
            calls += "pages ${account.storageKey} $timeline"
            return sessionPager(load = fetch).flow
        }

        override suspend fun forget(
            account: AccountKey,
            postKey: String,
        ) {
            calls += "forget ${account.storageKey} $postKey"
        }

        override suspend fun forgetAccount(account: AccountKey) {
            calls += "forgetAccount ${account.storageKey}"
        }
    }
}
