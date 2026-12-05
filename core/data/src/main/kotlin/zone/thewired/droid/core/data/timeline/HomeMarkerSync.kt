package zone.thewired.droid.core.data.timeline

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.data.sync.ApplicationScope
import zone.thewired.droid.core.logging.LogLevel
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.TimelineKeyOrder
import zone.thewired.droid.core.model.isNewer
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.has
import zone.thewired.droid.core.protocol.session.AccountSession
import zone.thewired.droid.core.protocol.session.Marker
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.protocol.session.TimelineApi
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/** How long a seen entry waits before it is written, so each account writes at most once in this time. */
private val WRITE_EVERY: Duration = 30.seconds

/** The name this class writes its log lines under. */
private const val LOG_TAG = "HomeMarkerSync"

/**
 * Shares the reader's place in the home timeline with the account's other clients through the server's marker
 * (decision 19), for accounts whose server keeps one; for the others it does nothing. The place is the newest
 * entry the reader has seen, and the marker is never moved back.
 *
 * Writes are throttled to one per account every 30 seconds, and what waits is written at once when the app goes
 * to the background. They run in the app's scope, so leaving a screen loses none. A failed write is not reported:
 * what it carried is tried again with the next one.
 */
@Singleton
public class HomeMarkerSync
    @Inject
    constructor(
        /** Opens the sessions the marker is read and written through. */
        private val sessions: SessionProvider,
        /** The scope the writes run in. */
        @param:ApplicationScope private val scope: CoroutineScope,
        /** Receives the breadcrumbs. */
        private val log: LogSink,
        /** The marker versions this device has dealt with; each write adds the one it made. */
        public val handled: HandledMarkers,
    ) {
        /** Where the home screen is asked to move to a place read on another device. */
        public val jumps: PlaceJumps = PlaceJumps()

        /** Guards [places] and everything in them. */
        private val lock = Mutex()

        /** What is known about each account's marker. */
        private val places = mutableMapOf<AccountKey, SharedPlace>()

        /** Whether the app has left for the background, where nothing waits: the process may be stopped any time. */
        private val hasLeft = MutableStateFlow(false)

        /** The server's marker of [account], or null when there is none, the server keeps none or it failed. */
        public suspend fun marker(account: AccountKey): Marker? {
            val timelines = sessions.sessionWithMarker(account)?.timelines ?: return null
            return when (val outcome = timelines.homeMarker()) {
                is Outcome.Failure -> {
                    debug("marker read failed: ${outcome.error}")
                    null
                }

                is Outcome.Success -> {
                    val marker = outcome.value
                    debug("marker read: ${if (marker == null) "absent" else "version ${marker.version}"}")
                    if (marker != null) lock.withLock { places.placeOf(account).confirm(marker.lastReadId) }
                    marker
                }
            }
        }

        /** The reader of [account] has seen the entry [entryId]; it is written later, if it is newer. */
        public fun save(
            account: AccountKey,
            entryId: String,
        ) {
            scope.launch {
                if (sessions.sessionWithMarker(account) != null) {
                    lock.withLock {
                        val place = places.placeOf(account)
                        place.queue(entryId)
                        schedule(account = account, place = place)
                    }
                }
            }
        }

        /** The app went to the background: writes what waits now, and from here on without waiting. */
        public fun onBackground() {
            hasLeft.value = true
            scope.launch {
                val waiting =
                    lock.withLock {
                        val behind = places.filterValues { it.pending != null }
                        behind.values.forEach { it.timer?.cancel() }
                        behind.keys.toList()
                    }
                debug("flush requested: ${waiting.size} waiting")
                waiting.forEach { account -> launch { write(account) } }
            }
        }

        /** The app came to the front: writes wait their turn again. */
        public fun onForeground() {
            hasLeft.value = false
        }

        /** Starts the wait before writing [place], unless nothing waits or the wait already runs. */
        private fun schedule(
            account: AccountKey,
            place: SharedPlace,
        ) {
            if (place.pending == null || place.timer?.isActive == true) return
            val wait = if (hasLeft.value) Duration.ZERO else WRITE_EVERY
            debug("write due in ${wait.inWholeSeconds}s")
            place.timer =
                scope.launch {
                    delay(wait)
                    // A child of the app's scope, not of the wait, so cancelling the wait never cuts a write off.
                    scope.launch { write(account) }
                }
        }

        /** Writes what waits for [account], if anything still does. */
        private suspend fun write(account: AccountKey) {
            val place = lock.withLock { places.placeOf(account) }
            place.writing.withLock {
                val entryId = lock.withLock { place.pending } ?: return
                val timelines = sessions.sessionWithMarker(account)?.timelines ?: return
                send(account = account, timelines = timelines, place = place, entryId = entryId)
            }
        }

        /** Writes [entryId], unless another client has already moved the server's marker that far. */
        private suspend fun send(
            account: AccountKey,
            timelines: TimelineApi,
            place: SharedPlace,
            entryId: String,
        ) {
            debug("marker write requested")
            when (val current = timelines.homeMarker()) {
                is Outcome.Failure -> {
                    failed(place = place, error = current.error)
                }

                is Outcome.Success -> {
                    val known = current.value?.lastReadId
                    val ahead = known?.takeUnless { TimelineKeyOrder.isNewer(key = entryId, than = it) }
                    if (ahead == null) {
                        move(account = account, timelines = timelines, place = place, entryId = entryId)
                    } else {
                        debug("server marker is as new, nothing written")
                        lock.withLock { place.confirm(ahead) }
                    }
                }
            }
        }

        /** Moves the server's marker of [account] to [entryId]. */
        private suspend fun move(
            account: AccountKey,
            timelines: TimelineApi,
            place: SharedPlace,
            entryId: String,
        ) {
            when (val outcome = timelines.saveHomeMarker(entryId)) {
                is Outcome.Failure -> {
                    failed(place = place, error = outcome.error)
                }

                is Outcome.Success -> {
                    debug("marker written")
                    lock.withLock { place.confirm(entryId) }
                    outcome.value?.let { handled.save(account = account, version = it.version) }
                }
            }
        }

        /** Keeps what waits for the next write, unless the server keeps no marker at all. */
        private suspend fun failed(
            place: SharedPlace,
            error: SessionError,
        ) {
            debug("marker write failed: $error")
            if (error is SessionError.Unsupported) lock.withLock { place.drop() }
        }

        /** Leaves the breadcrumb [message]. */
        private fun debug(message: String) {
            log.log(level = LogLevel.Debug, tag = LOG_TAG, message = message)
        }
    }

/** The session of [account] when its server keeps a home marker, else null. */
internal suspend fun SessionProvider.sessionWithMarker(account: AccountKey): AccountSession? =
    session(account)?.takeIf { it.capabilities.has(Capability.HomeMarker) }

/** What is known about the marker of [account], noted from now on when nothing was. */
internal fun MutableMap<AccountKey, SharedPlace>.placeOf(account: AccountKey): SharedPlace =
    getOrPut(account) { SharedPlace() }
