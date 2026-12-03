package zone.thewired.droid.core.push

import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.datastore.PushMarkStore
import zone.thewired.droid.core.logging.LogLevel
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.Notification
import zone.thewired.droid.core.protocol.session.Outcome
import javax.inject.Inject

/** The name this class writes its log lines under. */
private const val LOG_TAG = "PushCatchUp"

/** The most notifications one catch-up shows. */
private const val MAX_SHOWN = 5

/**
 * Shows an account's notifications that push has not shown yet: fetches the newest page, shows the
 * ones newer than the last shown (oldest first, at most [MAX_SHOWN]), and remembers the newest.
 * The first catch-up of an account shows only its newest notification.
 */
public class PushCatchUp
    @Inject
    constructor(
        /** Opens the session of an account. */
        private val sessions: SessionProvider,
        /** Remembers the newest notification shown per account. */
        private val marks: PushMarkStore,
        /** Writes what a system notification says. */
        private val text: PushNoticeText,
        /** Shows the notices. */
        private val notifier: PushNotifier,
        /** Receives the breadcrumbs. */
        private val log: LogSink,
    ) {
        /** Fetches the newest notifications of the account [key] and shows the new ones. */
        public suspend fun catchUp(key: AccountKey) {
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

        /** Shows the ones of [items], newest first, that are new for [key], and remembers the newest. */
        private suspend fun showNew(
            key: AccountKey,
            items: List<Notification>,
        ) {
            if (items.isEmpty()) {
                debug("page arrived: empty")
                return
            }
            val last = marks.lastShown(key.storageKey)
            val fresh = if (last == null) items.take(1) else items.takeWhile { it.id != last }
            debug("page arrived: ${items.size} notifications, ${fresh.size} new")
            val showing = fresh.take(MAX_SHOWN).asReversed()
            showing.forEach { notifier.show(text.notice(it)) }
            marks.setLastShown(account = key.storageKey, notificationId = items.first().id)
            debug("shown ${showing.size}")
        }

        /** Writes one step to the log. */
        private fun debug(message: String) {
            log.log(level = LogLevel.Debug, tag = LOG_TAG, message = message)
        }
    }
