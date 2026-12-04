package zone.thewired.droid.core.data.notifications

import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.updateAndGet
import kotlinx.coroutines.launch
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.data.streaming.StreamHub
import zone.thewired.droid.core.logging.LogLevel
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.Notification
import zone.thewired.droid.core.protocol.session.AccountSession
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.StreamEvent
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

/** The name this class writes its log lines under. */
private const val LOG_TAG = "UnreadNotifications"

/**
 * How many notifications each account has not read: asked of the server when someone starts
 * watching, raised by one for each notification that streams in, and set to zero when the
 * account marks its notifications read; [all] holds every account's last known count. Marking
 * read and refreshing also evict the displayed notifications the account has read. One instance
 * serves the whole app.
 */
@Singleton
public class UnreadNotifications
    @Inject
    constructor(
        /** Opens the session of an account. */
        private val sessions: SessionProvider,
        /** The live updates of each account. */
        private val hub: StreamHub,
        /** Receives the breadcrumbs. */
        private val log: LogSink,
        /** Drops displayed notifications the account has read. */
        private val eviction: NotificationEviction = NotificationEviction { _, _, _ -> },
    ) {
        /** The unread count of each account that has one. */
        private val counts = MutableStateFlow<Map<AccountKey, Int>>(emptyMap())

        /** The last known unread count of every account that was watched or refreshed; others are missing. */
        public val all: StateFlow<Map<AccountKey, Int>> = counts.asStateFlow()

        /** The streamed notifications already counted, so that two watchers of an account count each once. */
        private val counted: MutableSet<Pair<AccountKey, String>> = ConcurrentHashMap.newKeySet()

        /** The newest notification id each account was successfully marked read up to, in this process. */
        private val markedUpTo = ConcurrentHashMap<AccountKey, String>()

        /**
         * The unread count of the account [key], zero until it is known. Each new collector asks the
         * server again and follows the account's live updates for as long as it collects.
         */
        public fun count(key: AccountKey): Flow<Int> =
            channelFlow {
                launch { refresh(key) }
                launch {
                    hub.events(key).filterIsInstance<StreamEvent.NewNotification>().collect { event ->
                        if (counted.add(key to event.notification.id)) bump(key)
                    }
                }
                counts.map { it[key] ?: 0 }.distinctUntilChanged().collect { send(it) }
            }

        /**
         * Asks the server for the unread count of [key]; the count stays as it is when that fails. Then
         * evicts the displayed notifications the server's read marker shows as read.
         */
        public suspend fun refresh(key: AccountKey) {
            debug("refresh requested (${key.server.origin})")
            val session = sessions.session(key)
            if (session == null) {
                debug("refresh failed: no session")
                return
            }
            when (val outcome = session.notifications.unreadCount()) {
                is Outcome.Success -> {
                    counts.update { it + (key to outcome.value) }
                    debug("unread count: ${outcome.value}")
                }

                is Outcome.Failure -> {
                    debug("refresh failed: ${outcome.error}")
                }
            }
            evictRead(key = key, session = session)
        }

        /**
         * Asks the servers of all [keys] for their unread counts at once; a count stays as it is when
         * its call fails.
         */
        public suspend fun refreshEach(keys: Collection<AccountKey>) {
            debug("unread refresh requested for ${keys.size} accounts")
            coroutineScope {
                keys.forEach { key -> launch { refresh(key) } }
            }
        }

        /**
         * Sets the count of [key] to zero at once, then tells the server that everything up to the
         * notification [newestId] was read, unless that is already what it was last told for [key]. Either
         * way it evicts the displayed notifications that are now read; [loaded] are the notifications the screen
         * just loaded. When telling fails, the next call tries again and the next [refresh] corrects the count.
         */
        public suspend fun markRead(
            key: AccountKey,
            newestId: String,
            loaded: List<Notification> = emptyList(),
        ) {
            counts.update { it + (key to 0) }
            if (markedUpTo[key] == newestId) {
                debug("already marked read up to $newestId")
                eviction.evict(account = key, notifications = loaded, lastReadId = newestId)
                return
            }
            when (val outcome = sessions.session(key)?.run { notifications.markRead(newestId) }) {
                is Outcome.Success -> {
                    markedUpTo[key] = newestId
                    debug("marked read up to $newestId")
                    eviction.evict(account = key, notifications = loaded, lastReadId = newestId)
                }

                is Outcome.Failure -> {
                    debug("mark read failed: ${outcome.error}")
                    eviction.evict(account = key, notifications = loaded, lastReadId = null)
                }

                null -> {
                    debug("mark read failed: no session")
                }
            }
        }

        /** Reads [key]'s read marker through [session] and evicts what it shows as read. */
        private suspend fun evictRead(
            key: AccountKey,
            session: AccountSession,
        ) {
            val marker = session.notifications.readMarker()
            val lastReadId = (marker as? Outcome.Success)?.value
            debug(
                when {
                    marker is Outcome.Failure -> "read marker failed: ${marker.error}"
                    lastReadId == null -> "read marker: none"
                    else -> "read marker: $lastReadId"
                },
            )
            eviction.evict(account = key, notifications = emptyList(), lastReadId = lastReadId)
        }

        /** Raises the count of [key] by one. */
        private fun bump(key: AccountKey) {
            val updated = counts.updateAndGet { it + (key to (it[key] ?: 0) + 1) }
            debug("new notification, unread now ${updated.getValue(key)}")
        }

        /** Writes one step to the log. */
        private fun debug(message: String) {
            log.log(level = LogLevel.Debug, tag = LOG_TAG, message = message)
        }
    }
