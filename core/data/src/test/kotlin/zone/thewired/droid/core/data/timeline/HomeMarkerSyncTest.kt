package zone.thewired.droid.core.data.timeline

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.data.TestDoubles.MemoryHandledMarkers
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.session.Marker
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.testing.FailureDiagnostics
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/** When the reader's place reaches the server's home marker, on virtual time. */
@OptIn(ExperimentalCoroutinesApi::class)
class HomeMarkerSyncTest {
    @get:Rule
    val diagnostics = FailureDiagnostics()

    private val key = SampleData.accountKey()
    private val session = FakeAccountSession(key, Capabilities(setOf(Capability.HomeMarker)))

    /** The id the server's marker is at, or null when it was never set. */
    private var onServer: String? = null

    /** The ids written to the server, in order. */
    private val written = mutableListOf<String>()

    /** The session the account has, or null when it is gone. */
    private var current: FakeAccountSession? = session

    init {
        session.timelines.homeMarker = { Outcome.Success(onServer?.let { Marker(lastReadId = it, version = 3) }) }
        session.timelines.saveHomeMarker = { entryId ->
            written += entryId
            onServer = entryId
            Outcome.Success(Marker(lastReadId = entryId, version = 4))
        }
    }

    private val handled = MemoryHandledMarkers()

    private fun TestScope.newSync(): HomeMarkerSync =
        HomeMarkerSync(
            sessions = SessionProvider { current },
            scope = backgroundScope,
            log = diagnostics.log,
            handled = handled,
        )

    @Test
    fun `records the version each write made`() =
        runTest {
            val sync = newSync()
            sync.save(key, "1")
            pass(30.seconds)
            assertEquals(mapOf(key to 4L), handled.versions)
        }

    @Test
    fun `records no version when the write's answer names no marker`() =
        runTest {
            session.timelines.saveHomeMarker = { Outcome.Success(null) }
            val sync = newSync()
            sync.save(key, "1")
            pass(30.seconds)
            assertEquals(emptyMap(), handled.versions)
        }

    /** Lets [time] pass, and runs what is due by then. */
    private fun TestScope.pass(time: Duration) {
        advanceTimeBy(time)
        runCurrent()
    }

    @Test
    fun `writes the newest entry seen after half a minute`() =
        runTest {
            val sync = newSync()
            sync.save(key, "20")
            sync.save(key, "30")
            sync.save(key, "25")
            pass(29.seconds)
            assertEquals(emptyList(), written)
            pass(1.seconds)
            assertEquals(listOf("30"), written)
        }

    @Test
    fun `writes at most once in half a minute`() =
        runTest {
            val sync = newSync()
            sync.save(key, "1")
            pass(30.seconds)
            sync.save(key, "2")
            pass(20.seconds)
            sync.save(key, "3")
            pass(9.seconds)
            assertEquals(listOf("1"), written)
            pass(1.seconds)
            assertEquals(listOf("1", "3"), written)
        }

    @Test
    fun `never writes an id older than the last one written`() =
        runTest {
            val sync = newSync()
            sync.save(key, "100")
            pass(30.seconds)
            sync.save(key, "99")
            sync.save(key, "100")
            pass(60.seconds)
            assertEquals(listOf("100"), written)
        }

    @Test
    fun `never writes an id older than the server's`() =
        runTest {
            onServer = "500"
            val sync = newSync()
            sync.save(key, "400")
            pass(30.seconds)
            assertEquals(emptyList(), written)
            sync.save(key, "450")
            pass(30.seconds)
            assertEquals(listOf("homeMarker"), session.timelines.calls)
        }

    @Test
    fun `a marker that was read is not moved back`() =
        runTest {
            onServer = "500"
            val sync = newSync()
            assertEquals(Marker(lastReadId = "500", version = 3), sync.marker(key))
            sync.save(key, "500")
            pass(30.seconds)
            assertEquals(listOf("homeMarker"), session.timelines.calls)
        }

    @Test
    fun `writes at once when the app goes to the background and while it is there`() =
        runTest {
            val sync = newSync()
            sync.save(key, "1")
            runCurrent()
            sync.onBackground()
            runCurrent()
            assertEquals(listOf("1"), written)
            sync.save(key, "2")
            runCurrent()
            assertEquals(listOf("1", "2"), written)
            sync.onForeground()
            sync.save(key, "3")
            pass(29.seconds)
            assertEquals(listOf("1", "2"), written)
            pass(1.seconds)
            assertEquals(listOf("1", "2", "3"), written)
        }

    @Test
    fun `the background flush writes nothing when nothing waits`() =
        runTest {
            val sync = newSync()
            assertNull(sync.marker(key))
            sync.onBackground()
            runCurrent()
            assertEquals(listOf("homeMarker"), session.timelines.calls)
        }

    @Test
    fun `does nothing without the capability`() =
        runTest {
            val plain = FakeAccountSession(key)
            current = plain
            val sync = newSync()
            assertNull(sync.marker(key))
            sync.save(key, "1")
            sync.onBackground()
            pass(60.seconds)
            assertEquals(emptyList(), plain.timelines.calls)
        }

    @Test
    fun `reads no marker when there is none or the read fails`() =
        runTest {
            val sync = newSync()
            assertNull(sync.marker(key))
            session.timelines.homeMarker = { Outcome.Failure(SessionError.Network("down")) }
            assertNull(sync.marker(key))
        }

    @Test
    fun `tries a failed read again with the next save`() =
        runTest {
            val answer = session.timelines.homeMarker
            session.timelines.homeMarker = { Outcome.Failure(SessionError.Network("down")) }
            val sync = newSync()
            sync.save(key, "9")
            pass(30.seconds)
            assertEquals(emptyList(), written)
            session.timelines.homeMarker = answer
            sync.save(key, "8")
            pass(30.seconds)
            assertEquals(listOf("9"), written)
        }

    @Test
    fun `tries a failed write again with the next save`() =
        runTest {
            val answer = session.timelines.saveHomeMarker
            session.timelines.saveHomeMarker = { Outcome.Failure(SessionError.Network("down")) }
            val sync = newSync()
            sync.save(key, "9")
            pass(30.seconds)
            session.timelines.saveHomeMarker = answer
            pass(60.seconds)
            assertEquals(emptyList(), written)
            sync.save(key, "9")
            pass(30.seconds)
            assertEquals(listOf("9"), written)
        }

    @Test
    fun `drops what waits when the server turns out to keep no marker`() =
        runTest {
            session.timelines.homeMarker = { Outcome.Failure(SessionError.Unsupported(Capability.HomeMarker)) }
            val sync = newSync()
            sync.save(key, "9")
            pass(30.seconds)
            sync.onBackground()
            runCurrent()
            assertEquals(listOf("homeMarker"), session.timelines.calls)
        }

    @Test
    fun `writes nothing once the account is gone`() =
        runTest {
            val sync = newSync()
            sync.save(key, "9")
            runCurrent()
            current = null
            pass(30.seconds)
            assertEquals(emptyList(), session.timelines.calls)
        }
}
