package zone.thewired.droid.core.data.timeline

import androidx.paging.ExperimentalPagingApi
import androidx.paging.LoadType
import androidx.paging.PagingState
import androidx.paging.RemoteMediator
import zone.thewired.droid.core.data.paging.SessionErrorException
import zone.thewired.droid.core.database.PostCodec
import zone.thewired.droid.core.database.TimelineCursorEntity
import zone.thewired.droid.core.database.TimelineDao
import zone.thewired.droid.core.database.TimelinePostEntity
import zone.thewired.droid.core.logging.LogLevel
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.protocol.session.SessionError
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes

/** How long after a load from the top the saved timeline is shown without asking the server. */
private val FRESH_FOR: Duration = 5.minutes

/** Fills the saved [timeline] of [account] from the server through [fetch]. */
@OptIn(ExperimentalPagingApi::class)
internal class TimelineMediator(
    /** Where the saved timelines are written. */
    private val dao: TimelineDao,
    /** The `storageKey` of the account. */
    private val account: String,
    /** Which timeline, as `home`. */
    private val timeline: String,
    /** Tells how old the saved timeline is. */
    private val clock: Clock,
    /** Loads one page from the server. */
    private val fetch: suspend (Cursor?) -> Outcome<Page<Post>>,
    /** Where each step is noted for failure reports. */
    private val log: LogSink,
) : RemoteMediator<Int, TimelinePostEntity>() {
    override suspend fun initialize(): InitializeAction {
        val saved = dao.cursor(account = account, timeline = timeline)
        val isFresh =
            saved != null &&
                clock.now().toEpochMilliseconds() - saved.refreshedAtMillis < FRESH_FOR.inWholeMilliseconds
        log.noteCache(if (isFresh) "cache is fresh" else "cache is stale or empty")
        return if (isFresh) InitializeAction.SKIP_INITIAL_REFRESH else InitializeAction.LAUNCH_INITIAL_REFRESH
    }

    /** Loads what [loadType] asks for; nothing is ever prepended, since a refresh is what adds newer posts. */
    override suspend fun load(
        loadType: LoadType,
        state: PagingState<Int, TimelinePostEntity>,
    ): MediatorResult =
        when (loadType) {
            LoadType.REFRESH -> refresh()
            LoadType.PREPEND -> MediatorResult.Success(endOfPaginationReached = true)
            LoadType.APPEND -> append()
        }

    /** Fetches the newest page and saves it. */
    private suspend fun refresh(): MediatorResult =
        when (val outcome = fetch(null)) {
            is Outcome.Success -> save(outcome.value)
            is Outcome.Failure -> failed(outcome.error)
        }

    /** Joins [page], the newest one, to the saved timeline when it reaches it, and replaces the timeline if not. */
    private suspend fun save(page: Page<Post>): MediatorResult {
        val newest = dao.posts(account = account, timeline = timeline, limit = 1, offset = 0).firstOrNull()
        val saved = dao.cursor(account = account, timeline = timeline)
        val index = newest?.let { row -> page.items.indexOfFirst { it.timelineKey == row.postId } } ?: -1
        return if (newest != null && saved != null && index >= 0) {
            join(newer = page.items.take(index), top = newest.position, saved = saved)
        } else {
            replace(page)
        }
    }

    /** Saves the [newer] posts above the saved one at position [top], keeping where [saved] ends. */
    private suspend fun join(
        newer: List<Post>,
        top: Long,
        saved: TimelineCursorEntity,
    ): MediatorResult {
        val first = top - newer.size
        dao.append(
            posts = newer.mapIndexed { index, post -> post.toRow(first + index) },
            cursor = saved.copy(refreshedAtMillis = clock.now().toEpochMilliseconds()),
        )
        log.noteCache("refresh joined the cache: ${newer.size} new posts")
        return MediatorResult.Success(endOfPaginationReached = saved.next == null)
    }

    /** Saves [page] in place of the whole timeline. */
    private suspend fun replace(page: Page<Post>): MediatorResult {
        val size = page.items.size
        dao.replace(
            posts = page.items.mapIndexed { index, post -> post.toRow(index.toLong()) },
            cursor =
                TimelineCursorEntity(
                    account = account,
                    timeline = timeline,
                    next = page.next?.value,
                    nextPosition = size.toLong(),
                    refreshedAtMillis = clock.now().toEpochMilliseconds(),
                ),
        )
        val cursorState = if (page.next == null) "absent" else "present"
        log.noteCache("refresh replaced the cache: $size posts, next cursor $cursorState")
        return MediatorResult.Success(endOfPaginationReached = page.next == null)
    }

    /** Fetches the page older than the saved posts, if there is one. */
    private suspend fun append(): MediatorResult {
        val saved = dao.cursor(account = account, timeline = timeline)
        val next = saved?.next
        return if (saved == null || next == null) {
            log.noteCache("no older page")
            MediatorResult.Success(endOfPaginationReached = true)
        } else {
            when (val outcome = fetch(Cursor(next))) {
                is Outcome.Success -> appendPage(page = outcome.value, saved = saved)
                is Outcome.Failure -> failed(outcome.error)
            }
        }
    }

    /** Saves [page] below the posts that [saved] ends. */
    private suspend fun appendPage(
        page: Page<Post>,
        saved: TimelineCursorEntity,
    ): MediatorResult {
        val size = page.items.size
        dao.append(
            posts = page.items.mapIndexed { index, post -> post.toRow(saved.nextPosition + index) },
            cursor = saved.copy(next = page.next?.value, nextPosition = saved.nextPosition + size),
        )
        log.noteCache("older page saved: $size posts")
        return MediatorResult.Success(endOfPaginationReached = page.next == null)
    }

    /** The result of a load the server refused with [error]; what is saved stays. */
    private fun failed(error: SessionError): MediatorResult {
        log.noteCache("load failed: $error")
        return MediatorResult.Error(SessionErrorException(error))
    }

    /** This post as the row at [position] of the timeline. */
    private fun Post.toRow(position: Long): TimelinePostEntity =
        TimelinePostEntity(
            account = account,
            timeline = timeline,
            postId = timelineKey,
            position = position,
            payload = PostCodec.encode(this),
        )
}

/** Notes [message], a step of the timeline cache, for failure reports. */
internal fun LogSink.noteCache(message: String) {
    log(level = LogLevel.Debug, tag = "TimelineCache", message = message)
}
