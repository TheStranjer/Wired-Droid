package zone.thewired.droid.core.data.notifications

import zone.thewired.droid.core.datastore.DisplayedNotificationStore
import zone.thewired.droid.core.logging.LogLevel
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.Notification
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

/** The name this class writes its log lines under. */
private const val LOG_TAG = "DisplayedNotifications"

/** How long a displayed notification is remembered at most. */
private val KEEP_FOR: Duration = 24.hours

/**
 * The notifications already displayed on this phone, per account, so none is displayed twice. Entries the
 * account has read, and entries older than a day, are evicted by [evict]. One instance serves the app.
 */
@Singleton
public class DisplayedNotifications
    @Inject
    constructor(
        /** Where the ids are kept. */
        private val store: DisplayedNotificationStore,
        /** Tells when an id was added, and how old it is. */
        private val clock: Clock,
        /** Receives the breadcrumbs. */
        private val log: LogSink,
    ) : NotificationEviction {
        /** The ids of [account]'s notifications displayed so far. */
        public suspend fun displayed(account: AccountKey): Set<String> = store.displayed(account.storageKey).keys

        /** Remembers that [ids] of [account] were displayed now. */
        public suspend fun record(
            account: AccountKey,
            ids: Collection<String>,
        ) {
            if (ids.isEmpty()) return
            store.add(account = account.storageKey, ids = ids, at = clock.now())
            log.log(level = LogLevel.Debug, tag = LOG_TAG, message = "recorded ${ids.size} displayed")
        }

        /** Forgets the displayed notifications of [account] that were read or are too old. */
        override suspend fun evict(
            account: AccountKey,
            notifications: List<Notification>,
            lastReadId: String?,
        ) {
            val kept = store.displayed(account.storageKey)
            if (kept.isEmpty()) return
            val seen =
                notifications
                    .asSequence()
                    .filter { it.isSeen == true }
                    .map { it.id }
                    .toSet()
            val oldest = clock.now() - KEEP_FOR
            val done =
                kept.filter { (id, addedAt) ->
                    isDone(id = id, addedAt = addedAt, seen = seen, oldest = oldest, lastReadId = lastReadId)
                }
            val gone = done.keys
            if (gone.isNotEmpty()) store.remove(account = account.storageKey, ids = gone)
            log.log(level = LogLevel.Debug, tag = LOG_TAG, message = "evicted ${gone.size} of ${kept.size} displayed")
        }

        /** Whether the displayed [id], added at [addedAt], has been read or is too old to keep. */
        private fun isDone(
            id: String,
            addedAt: Instant,
            seen: Set<String>,
            oldest: Instant,
            lastReadId: String?,
        ): Boolean =
            id in seen ||
                addedAt <= oldest ||
                lastReadId?.let { NotificationIdOrder.compare(a = id, b = it) <= 0 } == true
    }
