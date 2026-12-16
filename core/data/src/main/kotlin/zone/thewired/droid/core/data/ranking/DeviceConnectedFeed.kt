package zone.thewired.droid.core.data.ranking

import zone.thewired.droid.core.data.connected.SEEN_WINDOW
import zone.thewired.droid.core.data.connected.SeenPosts
import zone.thewired.droid.core.data.connected.sinkSeen
import zone.thewired.droid.core.database.learning.DeviceImpressionDao
import zone.thewired.droid.core.database.learning.DeviceImpressionEntity
import zone.thewired.droid.core.database.learning.encodeFeatures
import zone.thewired.droid.core.logging.LogLevel
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.model.hasViewerInteracted
import zone.thewired.droid.core.protocol.session.AccountSession
import zone.thewired.droid.core.protocol.session.CandidateBatch
import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.protocol.session.RankingCandidate
import zone.thewired.droid.core.ranking.isScorable
import zone.thewired.droid.core.ranking.rank
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.Clock

/** The name this class writes its log lines under. */
private const val LOG_TAG = "DeviceConnectedFeed"

/** How many candidates one refresh asks for. */
private const val BATCH_SIZE = 500

/** How many posts one page shows. */
private const val PAGE_SIZE = 20

/** What parts a cursor's batch token from its offset. */
private const val CURSOR_SEPARATOR = ':'

/**
 * The Connected timeline ranked on the phone: a refresh fetches a candidate batch and ranks it with the reader's
 * model; later pages walk that ranking. Posts the reader saw lately go to the end of it, and those they read are
 * left out. Each post handed out is recorded as served, with its features.
 */
@Singleton
public class DeviceConnectedFeed
    @Inject
    constructor(
        /** The readers' trained models. */
        private val models: PersonalModelStore,
        /** Where served posts are recorded. */
        private val impressions: DeviceImpressionDao,
        /** Which posts each account has seen. */
        private val seen: SeenPosts,
        /** Tells the time. */
        private val clock: Clock,
        /** Receives the breadcrumbs. */
        private val log: LogSink,
    ) {
        /** The ranked batch of each account, by account `storageKey`; replaced on each refresh. */
        private val batches = ConcurrentHashMap<String, RankedBatch>()

        /** The page of [account]'s on-device Connected timeline at [cursor], fetched through [session]. */
        public suspend fun load(
            session: AccountSession,
            account: AccountKey,
            cursor: Cursor?,
        ): Outcome<Page<Post>> =
            if (cursor == null) {
                refresh(session = session, account = account)
            } else {
                resume(session = session, account = account, cursor = cursor)
            }

        /** Adds [millis] of time in view to the latest serving of the post [postId] to [account]. */
        public suspend fun recordDwell(
            account: AccountKey,
            postId: String,
            millis: Long,
        ) {
            val rows = impressions.addDwell(account = account.storageKey, postId = postId, millis = millis)
            debug("device dwell recorded ($rows served rows)")
        }

        /** Marks the latest serving of the post [postId] to [account] as engaged with. */
        public suspend fun markEngaged(
            account: AccountKey,
            postId: String,
        ) {
            val rows = impressions.markEngaged(account = account.storageKey, postId = postId)
            debug("device engagement recorded ($rows served rows)")
        }

        /** Fetches and ranks a new batch for [account] and serves its first page. */
        private suspend fun refresh(
            session: AccountSession,
            account: AccountKey,
        ): Outcome<Page<Post>> {
            debug("device batch requested")
            return when (val outcome = session.discovery.connectedCandidates(limit = BATCH_SIZE)) {
                is Outcome.Failure -> {
                    outcome
                }

                is Outcome.Success -> {
                    val batch = ranked(account = account, batch = outcome.value)
                    serve(session = session, account = account, batch = batch, offset = 0)
                }
            }
        }

        /** Ranks [batch] for [account] and keeps it as the account's current one. */
        private suspend fun ranked(
            account: AccountKey,
            batch: CandidateBatch,
        ): RankedBatch {
            val model = models.model(account)
            val presence = if (model == null) "absent" else "present"
            debug("device batch arrived: ${batch.candidates.size} candidates, model $presence")
            val isScorable = batch.isScorable()
            if (!isScorable) debug("batch schema ${batch.schema} not understood, server order kept")
            val scored = rank(candidates = batch.candidates, model = model.takeIf { isScorable })
            val ranked =
                RankedBatch(
                    token = clock.now().toEpochMilliseconds().toString(),
                    schema = batch.schema,
                    candidates = sunk(account = account, ranked = scored),
                )
            batches[account.storageKey] = ranked
            return ranked
        }

        /** [ranked] with the posts [account] has seen lately moved to the end, and those it read left out. */
        private suspend fun sunk(
            account: AccountKey,
            ranked: List<RankingCandidate>,
        ): List<RankingCandidate> {
            val met = seen.since(account = account, age = SEEN_WINDOW)
            val kept = sinkSeen(posts = ranked, id = { it.postId }, seen = met)
            debug("seen sunk: ${kept.count { it.postId in met }} posts, read left out: ${ranked.size - kept.size}")
            return kept
        }

        /** Serves the page [cursor] points at, or ends the list when its batch is no longer the account's. */
        private suspend fun resume(
            session: AccountSession,
            account: AccountKey,
            cursor: Cursor,
        ): Outcome<Page<Post>> {
            val position = parseCursor(cursor.value)
            val batch = batches[account.storageKey]?.takeIf { it.token == position?.first }
            if (position == null || batch == null) {
                debug("device batch unknown, list ended")
                return Outcome.Success(endPage())
            }
            return serve(session = session, account = account, batch = batch, offset = position.second)
        }

        /**
         * The page of [batch] that starts at [offset], with its posts fetched through [session]. Posts the reader
         * acted on, as the server reports, are neither shown nor recorded, so a page may be short or empty.
         */
        private suspend fun serve(
            session: AccountSession,
            account: AccountKey,
            batch: RankedBatch,
            offset: Int,
        ): Outcome<Page<Post>> {
            val slice = batch.candidates.drop(offset).take(PAGE_SIZE)
            if (slice.isEmpty()) return Outcome.Success(endPage())
            return when (val outcome = session.timelines.posts(slice.map { it.postId })) {
                is Outcome.Failure -> {
                    outcome
                }

                is Outcome.Success -> {
                    val unread = outcome.value.filterNot { it.hasViewerInteracted() }
                    val posts = record(account = account, batch = batch, posts = unread)
                    val actedOn = outcome.value.size - unread.size
                    debug("device page served: offset $offset, ${posts.size} posts, $actedOn acted on left out")
                    val end = offset + PAGE_SIZE
                    val next = if (end < batch.candidates.size) cursorAt(token = batch.token, offset = end) else null
                    Outcome.Success(Page(items = posts, next = next, previous = null))
                }
            }
        }

        /** Records [posts] of [batch] as served to [account] and returns them with the server's reasons. */
        private suspend fun record(
            account: AccountKey,
            batch: RankedBatch,
            posts: List<Post>,
        ): List<Post> {
            val candidates = batch.candidates.associateBy { it.postId }
            val servedAtMillis = clock.now().toEpochMilliseconds()
            impressions.insertServed(
                posts.map { post ->
                    val candidate = candidates.getValue(post.id)
                    DeviceImpressionEntity(
                        account = account.storageKey,
                        postId = post.id,
                        servedAtMillis = servedAtMillis,
                        features = encodeFeatures(candidate.features),
                        schema = batch.schema,
                        serverScore = candidate.serverScore,
                        isExploration = candidate.isExploration,
                    )
                },
            )
            return posts.map { it.copy(connectedReasons = candidates.getValue(it.id).reasons) }
        }

        /** Writes one step to the log. */
        private fun debug(message: String) {
            log.log(level = LogLevel.Debug, tag = LOG_TAG, message = message)
        }

        /** A batch of candidates in the order its pages are served. */
        private data class RankedBatch(
            /** Tells this batch from the account's earlier ones. */
            val token: String,
            /** The batch's feature schema. */
            val schema: Int,
            /** The candidates, ranked. */
            val candidates: List<RankingCandidate>,
        )
    }

/** The batch token and offset [value] names, or null when it is not a cursor of this feed. */
internal fun parseCursor(value: String): Pair<String, Int>? {
    val offset =
        value
            .substringAfter(delimiter = CURSOR_SEPARATOR, missingDelimiterValue = "")
            .toIntOrNull()
            ?.takeIf { it >= 0 }
            ?: return null
    return value.substringBefore(CURSOR_SEPARATOR) to offset
}

/** The cursor for the page at [offset] of the batch [token]. */
internal fun cursorAt(
    token: String,
    offset: Int,
): Cursor = Cursor(value = "$token$CURSOR_SEPARATOR$offset")

/** A page with nothing on it and nowhere to go from it. */
internal fun endPage(): Page<Post> = Page(items = emptyList(), next = null, previous = null)
