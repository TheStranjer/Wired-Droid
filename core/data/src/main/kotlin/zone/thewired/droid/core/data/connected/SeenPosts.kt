package zone.thewired.droid.core.data.connected

import zone.thewired.droid.core.database.SeenPostDao
import zone.thewired.droid.core.logging.LogLevel
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.AccountKey
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Instant

/** The name this class writes its log lines under. */
private const val LOG_TAG = "SeenPosts"

/** How long after a post was first seen it is remembered. */
private val SEEN_KEPT = 7.days

/** Which Connected posts each account has seen, remembered on the phone and never sent anywhere. */
@Singleton
public class SeenPosts
    @Inject
    constructor(
        /** Where the seen posts are stored. */
        private val dao: SeenPostDao,
        /** Tells the time. */
        private val clock: Clock,
        /** Receives the breadcrumbs. */
        private val log: LogSink,
    ) {
        /**
         * Records that [account] has [seen] each post, a pair of its id and the milliseconds it was in view, and
         * forgets the posts of every account that are too old to keep.
         */
        public suspend fun record(
            account: AccountKey,
            seen: List<Pair<String, Long>>,
        ) {
            val now = clock.now()
            seen.forEach { (postId, dwellMillis) ->
                dao.record(
                    account = account.storageKey,
                    postId = postId,
                    nowMillis = now.toEpochMilliseconds(),
                    dwellMillis = dwellMillis,
                )
            }
            val _ = dao.pruneBefore((now - SEEN_KEPT).toEpochMilliseconds())
            debug("seen recorded: ${seen.size} posts")
        }

        /** The posts [account] first saw no longer than [age] ago, by post id. */
        public suspend fun since(
            account: AccountKey,
            age: Duration,
        ): Map<String, SeenPost> {
            val sinceMillis = (clock.now() - age).toEpochMilliseconds()
            val rows = dao.seenSince(account = account.storageKey, sinceMillis = sinceMillis)
            debug("seen read: ${rows.size} posts within ${age.inWholeHours}h")
            return rows.associate { row ->
                row.postId to
                    SeenPost(
                        firstSeenAt = Instant.fromEpochMilliseconds(row.firstSeenAtMillis),
                        dwell = row.dwellMillis.milliseconds,
                    )
            }
        }

        /** Writes one step to the log. */
        private fun debug(message: String) {
            log.log(level = LogLevel.Debug, tag = LOG_TAG, message = message)
        }
    }
