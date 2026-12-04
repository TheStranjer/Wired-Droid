package zone.thewired.droid.core.push

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.data.notifications.DisplayedNotifications
import zone.thewired.droid.core.data.notifications.NotificationIdOrder
import zone.thewired.droid.core.datastore.PushMarkStore
import zone.thewired.droid.core.logging.LogLevel
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.Notification
import zone.thewired.droid.core.protocol.session.Outcome
import javax.inject.Inject
import javax.inject.Singleton

/** The name this class writes its log lines under. */
private const val LOG_TAG = "PushCatchUp"

/** The most notifications one catch-up shows. */
private const val MAX_SHOWN = 5

/**
 * Shows an account's notifications that push has not shown yet: fetches the newest page, shows the
 * ones newer than the last shown that were neither displayed before nor seen on the server (oldest
 * first, at most [MAX_SHOWN]), and remembers them and the newest id. Before that it evicts the
 * remembered ones that were seen or are too old. The first catch-up of an account shows only its newest
 * notification. Catch-ups run one at a time.
 */
@Singleton
public class PushCatchUp
    @Inject
    constructor(
        /** Opens the session of an account. */
        private val sessions: SessionProvider,
        /** Remembers the newest notification shown per account. */
        private val marks: PushMarkStore,
        /** Remembers every notification displayed per account. */
        private val displayed: DisplayedNotifications,
        /** Writes what a system notification says. */
        private val text: PushNoticeText,
        /** Shows the notices. */
        private val notifier: PushNotifier,
        /** Receives the breadcrumbs. */
        private val log: LogSink,
    ) {
        /** Runs one catch-up at a time, so two pushes that arrive together show each notification once. */
        private val lock = Mutex()

        /** Fetches the newest notifications of the account [key] and shows the new ones. */
        public suspend fun catchUp(key: AccountKey) {
            lock.withLock { fetchAndShow(key) }
        }

        /** The work of one catch-up of [key]; only run while holding [lock]. */
        private suspend fun fetchAndShow(key: AccountKey) {
            debug("catch-up requested")
            val session = sessions.session(key)
            if (session == null) {
                debug("no session for ${key.storageKey}")
                return
            }
            when (val outcome = session.notifications.notifications(cursor = null)) {
                is Outcome.Success -> showNew(key, outcome.value.items)
                is Outcome.Failure -> debug("fetch failed: ${outcome.error}")
            }
        }

        /** Shows the ones of [items] that are new for [key], and remembers them and the newest id. */
        private suspend fun showNew(
            key: AccountKey,
            items: List<Notification>,
        ) {
            if (items.isEmpty()) {
                debug("page arrived: empty")
                return
            }
            val last = marks.lastShown(key.storageKey)
            displayed.evict(key, items, lastReadId = null)
            val already = displayed.displayed(key)
            val candidates =
                items
                    .asSequence()
                    .filter { it.isSeen != true && it.id !in already }
                    .filter { last == null || NotificationIdOrder.compare(a = it.id, b = last) > 0 }
                    .sortedWith(compareByDescending(NotificationIdOrder) { it.id })
                    .toList()
            val showing = (if (last == null) candidates.take(1) else candidates.take(MAX_SHOWN)).asReversed()
            debug("page arrived: ${items.size} notifications, ${candidates.size} new")
            showing.forEach { notifier.show(notice = text.notice(it), target = it.pushTarget(key)) }
            displayed.record(key, showing.map { it.id })
            val newest = items.maxOfWith(NotificationIdOrder) { it.id }
            marks.setLastShown(account = key.storageKey, notificationId = newest)
            debug("shown ${showing.size}")
        }

        /** Writes one step to the log. */
        private fun debug(message: String) {
            log.log(level = LogLevel.Debug, tag = LOG_TAG, message = message)
        }
    }
