package zone.thewired.droid

import kotlinx.coroutines.CoroutineScope
import zone.thewired.droid.TestDoubles.FakeAccountRepository
import zone.thewired.droid.TestDoubles.account
import zone.thewired.droid.core.data.AccountRepository
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.data.notifications.UnreadNotifications
import zone.thewired.droid.core.data.streaming.StreamHub
import zone.thewired.droid.core.data.timeline.HomeMarkerSync
import zone.thewired.droid.core.data.timeline.TimelineAnchors
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.place.ReadingPlaceSources

/** Fakes of what the check for a place read elsewhere reads. */
internal object PlaceTestDoubles {
    /** A [HomeMarkerSync] over [sessions] that remembers the versions dealt with in memory. */
    fun markers(
        sessions: SessionProvider,
        scope: CoroutineScope,
        log: LogSink,
    ): HomeMarkerSync =
        HomeMarkerSync(
            sessions = sessions,
            scope = scope,
            log = log,
            handled = TimelineTestDoubles.MemoryHandledMarkers(),
        )

    /**
     * The sources of a check whose server is reached through [sessions] and [markers], where this device's place
     * is what [anchors] answer, and the active account is the first one of [accounts].
     */
    fun sources(
        sessions: SessionProvider,
        markers: HomeMarkerSync,
        scope: CoroutineScope,
        anchors: TimelineAnchors = TimelineTestDoubles.RecordingTimelineAnchors(),
        accounts: AccountRepository = FakeAccountRepository(listOf(account("1"))),
    ): ReadingPlaceSources {
        val log = LogSink { _, _, _ -> }
        return ReadingPlaceSources(
            accounts = accounts,
            sessions = sessions,
            markers = markers,
            anchors = anchors,
            unread = UnreadNotifications(sessions, StreamHub(sessions = sessions, scope = scope), log),
        )
    }
}
