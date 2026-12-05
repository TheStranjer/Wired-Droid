package zone.thewired.droid.place

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import zone.thewired.droid.core.data.sync.ApplicationScope
import zone.thewired.droid.core.data.timeline.PlaceJump
import zone.thewired.droid.core.logging.LogLevel
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.has
import zone.thewired.droid.core.protocol.session.AccountSession
import zone.thewired.droid.core.protocol.session.Marker
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.navigation.NavigationSnapshot
import zone.thewired.droid.navigation.isInTheMiddle
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

/** The shortest time between two checks. */
private val CHECK_EVERY: Duration = 30.seconds

/** The name this class writes its log lines under. */
private const val LOG_TAG = "ReadingPlaceSync"

/**
 * Looks, each time the app comes to the front, for a home place the active account read on another device
 * (decision 19). A newer one is gone to at once, unless the reader is in the middle of something; then
 * [question] asks first. The same check refreshes the unread notifications, which never ask. Nothing else
 * triggers it, so two clients in use at once may be in different places.
 */
@Singleton
class ReadingPlaceSync
    @Inject
    constructor(
        /** The accounts, their servers and the places this device knows. */
        private val sources: ReadingPlaceSources,
        /** Tells how long ago the last check was. */
        private val clock: Clock,
        /** The scope the checks run in. */
        @param:ApplicationScope private val scope: CoroutineScope,
        /** Receives the breadcrumbs. */
        private val log: LogSink,
    ) {
        /** Where the reader is, as the navigation on screen tells it; null while none is shown. */
        private val reader = MutableStateFlow<StateFlow<NavigationSnapshot>?>(null)

        /** What is being asked. */
        private val asking = MutableStateFlow<PlaceQuestion?>(null)

        /** The question the reader has not answered yet, or null. */
        val question: StateFlow<PlaceQuestion?> = asking.asStateFlow()

        /** When the last check started, or null before the first. Only lifecycle callbacks touch it. */
        private var checkedAt: Instant? = null

        /** The last check started, which a new one replaces. */
        private var checking: Job? = null

        /** The navigation on screen says where the reader is through [snapshot]. */
        fun follow(snapshot: StateFlow<NavigationSnapshot>) {
            reader.value = snapshot
        }

        /** The navigation that told through [snapshot] is gone. */
        fun unfollow(snapshot: StateFlow<NavigationSnapshot>) {
            reader.update { followed -> followed?.takeUnless { it === snapshot } }
        }

        /** The app came to the front, from a cold start or from the background: checks, unless it just did. */
        fun onForeground() {
            val now = clock.now()
            val since = checkedAt?.let { now - it }
            if (since != null && since < CHECK_EVERY) {
                debug("not checked, the last check was ${since.inWholeSeconds}s ago")
                return
            }
            checkedAt = now
            checking?.cancel()
            checking = scope.launch { check() }
        }

        /** The reader answered [asked] with going there; the caller shows the home screen. */
        fun goThere(asked: PlaceQuestion) {
            if (!asking.compareAndSet(expect = asked, update = null)) return
            debug("answered: go there")
            jump(account = asked.account, marker = asked.marker)
        }

        /** The reader answered [asked] with staying here; the same marker is not asked about again. */
        fun stayHere(asked: PlaceQuestion) {
            if (!asking.compareAndSet(expect = asked, update = null)) return
            debug("answered: stay here")
            record(account = asked.account, marker = asked.marker)
        }

        /** One check of the active account, when its server keeps a home marker. */
        private suspend fun check() {
            debug("check requested")
            val account =
                sources.accounts.activeAccount
                    .first()
                    ?.key
                    ?: return
            val session =
                sources.sessions
                    .session(account)
                    ?.takeIf { it.capabilities.has(Capability.HomeMarker) }
                    ?: return
            coroutineScope {
                launch { sources.unread.refresh(account) }
                launch { checkHome(account = account, session = session) }
            }
        }

        /** Goes to a newer home place of [account], or asks about it, as where the reader is says. */
        private suspend fun checkHome(
            account: AccountKey,
            session: AccountSession,
        ) {
            val marker = sources.newerMarker(account = account, debug = ::debug) ?: return
            // After a cold start the navigation takes a moment to be shown and to say where the reader is.
            val here = reader.filterNotNull().first().first { it.stacks.isNotEmpty() }
            if (here.isInTheMiddle()) {
                debug("reader in the middle, asking")
                val outcome = session.timelines.post(marker.lastReadId)
                if (outcome is Outcome.Failure) debug("destination not fetched: ${outcome.error}")
                val post = (outcome as? Outcome.Success)?.value
                asking.value = PlaceQuestion(account = account, marker = marker, post = post)
            } else {
                debug("reader not in the middle, jumping")
                jump(account = account, marker = marker)
            }
        }

        /** Asks the home screen of [account] to go to [marker], and notes the marker as dealt with. */
        private fun jump(
            account: AccountKey,
            marker: Marker,
        ) {
            sources.markers.jumps.request(
                PlaceJump(account = account, entryId = marker.lastReadId, version = marker.version),
            )
            record(account = account, marker = marker)
        }

        /** Notes that [marker] of [account] has been dealt with. */
        private fun record(
            account: AccountKey,
            marker: Marker,
        ) {
            scope.launch { sources.markers.handled.save(account = account, version = marker.version) }
        }

        /** Leaves the breadcrumb [message]. */
        private fun debug(message: String) {
            log.log(level = LogLevel.Debug, tag = LOG_TAG, message = message)
        }
    }
