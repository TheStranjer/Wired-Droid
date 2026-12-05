package zone.thewired.droid.core.data.timeline

import androidx.paging.ExperimentalPagingApi
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.flatMap
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import zone.thewired.droid.core.database.PostCodec
import zone.thewired.droid.core.database.WiredDatabase
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import javax.inject.Inject
import kotlin.time.Clock

/** How many posts a page holds: the page size servers are asked for. */
private const val PAGE_SIZE = 20

/** A [TimelineCache] kept in the app's database. */
internal class RoomTimelineCache
    @Inject
    constructor(
        /** The app's database. */
        private val database: WiredDatabase,
        /** Tells how old a saved timeline is. */
        private val clock: Clock,
        /** Where each step is noted for failure reports. */
        private val log: LogSink,
    ) : TimelineCache {
        @OptIn(ExperimentalPagingApi::class)
        override fun pages(
            account: AccountKey,
            timeline: String,
            fetch: suspend (Cursor?) -> Outcome<Page<Post>>,
        ): Flow<PagingData<Post>> =
            flow {
                val start = database.timelinePagingDao().anchorIndex(account = account.storageKey, timeline = timeline)
                log.noteCache("saved timeline opens $start posts down")
                emitAll(
                    Pager(
                        config = PagingConfig(pageSize = PAGE_SIZE, enablePlaceholders = false),
                        initialKey = start,
                        remoteMediator =
                            TimelineMediator(
                                dao = database.timelineDao(),
                                account = account.storageKey,
                                timeline = timeline,
                                clock = clock,
                                fetch = fetch,
                                log = log,
                            ),
                        pagingSourceFactory = {
                            database.timelinePagingDao().pagingSource(account = account.storageKey, timeline = timeline)
                        },
                    ).flow,
                )
            }.map { data ->
                // A row this version cannot decode is skipped, not shown broken.
                data.flatMap { row -> listOfNotNull(PostCodec.decode(row.payload)) }
            }

        override suspend fun forget(
            account: AccountKey,
            postKey: String,
        ) {
            database.timelineDao().deletePost(account = account.storageKey, postId = postKey)
        }

        override suspend fun forgetAccount(account: AccountKey) {
            val dao = database.timelineDao()
            dao.clearAccountPosts(account.storageKey)
            dao.clearAccountCursors(account.storageKey)
            log.noteCache("forgot the saved timelines of an account")
        }
    }
