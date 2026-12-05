package zone.thewired.droid.place

import androidx.navigation3.runtime.NavKey
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import zone.thewired.droid.PlaceTestDoubles
import zone.thewired.droid.TestDoubles.FakeAccountRepository
import zone.thewired.droid.TestDoubles.account
import zone.thewired.droid.TimelineTestDoubles.RecordingTimelineAnchors
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.data.StoredAccount
import zone.thewired.droid.core.data.timeline.HomeMarkerSync
import zone.thewired.droid.core.data.timeline.PlaceJump
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.session.Marker
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.testing.FailureDiagnostics
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import zone.thewired.droid.navigation.Home
import zone.thewired.droid.navigation.NavigationSnapshot
import zone.thewired.droid.navigation.Notifications
import zone.thewired.droid.navigation.Tab
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

/** When the app looks for a place read on another device, and what it does with one. */
@OptIn(ExperimentalCoroutinesApi::class)
class ReadingPlaceSyncTest {
    @get:Rule
    val diagnostics = FailureDiagnostics()

    private val key = account("1").key
    private var session = FakeAccountSession(key, Capabilities(setOf(Capability.HomeMarker)))
    private val anchors = RecordingTimelineAnchors()
    private val post = SampleData.post("200")

    /** The server's home marker, or null when it was never set. */
    private var onServer: Marker? = Marker(lastReadId = "200", version = 5)

    private var now = Instant.fromEpochSeconds(1_700_000_000)

    private val clock =
        object : Clock {
            override fun now(): Instant = now
        }

    private val atHome =
        NavigationSnapshot(
            selectedTab = Tab.Home,
            stacks = mapOf(Tab.Home to listOf<NavKey>(Home(key.storageKey))),
            isDialogOpen = false,
            hasUnsentText = false,
            isSendInFlight = false,
        )

    private val elsewhere =
        atHome.copy(
            selectedTab = Tab.Notifications,
            stacks = atHome.stacks + (Tab.Notifications to listOf<NavKey>(Notifications(key.storageKey))),
        )

    private val snapshot = MutableStateFlow(atHome)

    /** The jumps the home screen would take, in order. */
    private val jumps = mutableListOf<PlaceJump>()

    private lateinit var markers: HomeMarkerSync

    private fun answer() {
        session.timelines.homeMarker = { Outcome.Success(onServer) }
        session.timelines.post = { Outcome.Success(post) }
        session.notifications.unreadCount = { Outcome.Success(3) }
    }

    /** A check over the fakes, whose jumps are collected, told where the reader is unless [isShown] is false. */
    private fun TestScope.newSync(
        isShown: Boolean = true,
        accounts: List<StoredAccount> = listOf(account("1")),
    ): Pair<ReadingPlaceSync, ReadingPlaceSources> {
        answer()
        val sessions = SessionProvider { session }
        markers = PlaceTestDoubles.markers(sessions, backgroundScope, diagnostics.log)
        val sources =
            PlaceTestDoubles.sources(
                sessions = sessions,
                markers = markers,
                scope = backgroundScope,
                anchors = anchors,
                accounts = FakeAccountRepository(accounts),
            )
        val sync = ReadingPlaceSync(sources = sources, clock = clock, scope = backgroundScope, log = diagnostics.log)
        if (isShown) sync.follow(snapshot)
        backgroundScope.launch { markers.jumps.forAccount(key).collect { jumps += it } }
        return sync to sources
    }

    /** Lets [away] pass, brings the app to the front and runs what follows. */
    private fun TestScope.open(
        sync: ReadingPlaceSync,
        away: Duration = 31.seconds,
    ) {
        now += away
        sync.onForeground()
        runCurrent()
    }

    private fun markerReads(): Int = session.timelines.calls.count { it == "homeMarker" }

    private suspend fun handled(): Long? = markers.handled.version(key)

    @Test
    fun `a cold start checks once`() =
        runTest {
            val (sync) = newSync()
            open(sync)
            assertEquals(1, markerReads())
        }

    @Test
    fun `returns within half a minute check once, and a later one again`() =
        runTest {
            val (sync) = newSync()
            open(sync)
            open(sync, away = 10.seconds)
            open(sync, away = 19.seconds)
            assertEquals(1, markerReads())
            open(sync, away = 1.seconds)
            assertEquals(2, markerReads())
        }

    @Test
    fun `asks the server nothing without the capability`() =
        runTest {
            session = FakeAccountSession(key)
            val (sync) = newSync()
            open(sync)
            assertEquals(emptyList(), session.timelines.calls)
            assertEquals(emptyList(), session.notifications.calls)
        }

    @Test
    fun `asks the server nothing without an account`() =
        runTest {
            val (sync) = newSync(accounts = emptyList())
            open(sync)
            assertEquals(emptyList(), session.timelines.calls)
        }

    @Test
    fun `does nothing without a marker`() =
        runTest {
            onServer = null
            val (sync) = newSync()
            open(sync)
            assertEquals(emptyList(), jumps)
            assertNull(sync.question.value)
        }

    @Test
    fun `does nothing with a marker that is not newer than the device's place`() =
        runTest {
            val (sync) = newSync()
            anchors.saved = "200"
            open(sync)
            anchors.saved = "300"
            open(sync)
            assertEquals(emptyList(), jumps)
            assertNull(handled())
        }

    @Test
    fun `does nothing with a version this device already dealt with`() =
        runTest {
            val (sync) = newSync()
            markers.handled.save(key, 5)
            open(sync)
            snapshot.value = elsewhere
            open(sync)
            assertEquals(emptyList(), jumps)
            assertNull(sync.question.value)
        }

    @Test
    fun `jumps to a newer place and records it when the reader is not in the middle`() =
        runTest {
            anchors.saved = "100"
            val (sync) = newSync()
            open(sync)
            assertEquals(listOf(PlaceJump(account = key, entryId = "200", version = 5)), jumps)
            assertEquals(5L, handled())
            assertNull(sync.question.value)
            assertEquals(listOf("homeMarker"), session.timelines.calls)
        }

    @Test
    fun `waits for the navigation to say where the reader is`() =
        runTest {
            val (sync) = newSync(isShown = false)
            open(sync)
            assertEquals(emptyList(), jumps)
            snapshot.value = atHome.copy(stacks = emptyMap())
            sync.follow(snapshot)
            runCurrent()
            assertEquals(emptyList(), jumps)
            snapshot.value = atHome
            runCurrent()
            assertEquals(1, jumps.size)
        }

    @Test
    fun `forgets a navigation that is gone`() =
        runTest {
            val (sync) = newSync()
            sync.unfollow(snapshot)
            open(sync)
            assertEquals(emptyList(), jumps)
        }

    @Test
    fun `asks, without recording, when the reader is in the middle`() =
        runTest {
            snapshot.value = elsewhere
            val (sync) = newSync()
            open(sync)
            assertEquals(
                PlaceQuestion(account = key, marker = checkNotNull(onServer), post = post),
                sync.question.value,
            )
            assertEquals(emptyList(), jumps)
            assertNull(handled())
        }

    @Test
    fun `asks without naming the post when it cannot be fetched`() =
        runTest {
            snapshot.value = elsewhere
            val (sync) = newSync()
            session.timelines.post = { Outcome.Failure(SessionError.NotFound) }
            open(sync)
            val asked = checkNotNull(sync.question.value)
            assertNull(asked.post)
        }

    @Test
    fun `going there jumps and records, once`() =
        runTest {
            snapshot.value = elsewhere
            val (sync) = newSync()
            open(sync)
            val asked = checkNotNull(sync.question.value)
            sync.goThere(asked)
            runCurrent()
            sync.goThere(asked)
            runCurrent()
            assertEquals(listOf(PlaceJump(account = key, entryId = "200", version = 5)), jumps)
            assertEquals(5L, handled())
            assertNull(sync.question.value)
        }

    @Test
    fun `staying records the version, so only a newer one asks again`() =
        runTest {
            snapshot.value = elsewhere
            val (sync) = newSync()
            open(sync)
            val asked = checkNotNull(sync.question.value)
            sync.stayHere(asked)
            runCurrent()
            sync.stayHere(asked)
            assertEquals(5L, handled())
            open(sync)
            assertNull(sync.question.value)
            onServer = Marker(lastReadId = "201", version = 6)
            open(sync)
            assertEquals(onServer, sync.question.value?.marker)
            assertEquals(emptyList(), jumps)
        }

    @Test
    fun `refreshes the unread badge without asking when only notifications moved`() =
        runTest {
            onServer = null
            snapshot.value = elsewhere
            val (sync, sources) = newSync()
            open(sync)
            assertEquals(mapOf(key to 3), sources.unread.all.value)
            assertNull(sync.question.value)
        }
}
