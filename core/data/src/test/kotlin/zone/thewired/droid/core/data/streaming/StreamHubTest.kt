package zone.thewired.droid.core.data.streaming

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.protocol.session.StreamEvent
import zone.thewired.droid.core.testing.FailureDiagnostics
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class StreamHubTest {
    @get:Rule
    val diagnostics = FailureDiagnostics()

    private val key = SampleData.accountKey()
    private val upstream = MutableSharedFlow<StreamEvent>()
    private val session = FakeAccountSession(account = key)
    private var isOpen = false
    private var opened = 0

    init {
        session.streaming.events = { upstream.onStart { markOpened() }.onCompletion { isOpen = false } }
    }

    private fun markOpened() {
        opened++
        isOpen = true
    }

    private fun <T> Flow<T>.launchCollecting(
        scope: CoroutineScope,
        into: MutableList<T>,
    ): Job = scope.launch { collect { into += it } }

    private fun <T> Flow<T>.collectInto(
        scope: CoroutineScope,
        into: MutableList<T>,
    ) {
        scope.launch { collect { into += it } }
    }

    @Test
    fun `two collectors share one upstream subscription`() =
        runTest {
            val hub = StreamHub(sessions = { session }, scope = backgroundScope)
            val first = mutableListOf<StreamEvent>()
            val second = mutableListOf<StreamEvent>()
            hub.events(key).collectInto(backgroundScope, first)
            hub.events(key).collectInto(backgroundScope, second)
            runCurrent()
            assertTrue(isOpen)
            val event = StreamEvent.PostDeleted("1")
            upstream.emit(event)
            runCurrent()
            assertEquals(listOf<StreamEvent>(event), first)
            assertEquals(listOf<StreamEvent>(event), second)
            assertEquals(1, opened)
            assertEquals(listOf("events"), session.streaming.calls)
        }

    @Test
    fun `stops the upstream five seconds after the last collector left`() =
        runTest {
            val hub = StreamHub(sessions = { session }, scope = backgroundScope)
            val job = hub.events(key).launchCollecting(backgroundScope, mutableListOf<StreamEvent>())
            runCurrent()
            assertTrue(isOpen)
            job.cancel()
            runCurrent()
            advanceTimeBy(4_999)
            runCurrent()
            assertTrue(isOpen)
            advanceTimeBy(2)
            runCurrent()
            assertFalse(isOpen)
        }

    @Test
    fun `reuses the connection of a collector that returns within the timeout`() =
        runTest {
            val hub = StreamHub(sessions = { session }, scope = backgroundScope)
            val first = hub.events(key).launchCollecting(backgroundScope, mutableListOf<StreamEvent>())
            runCurrent()
            first.cancel()
            runCurrent()
            advanceTimeBy(1_000)
            hub.events(key).collectInto(backgroundScope, mutableListOf<StreamEvent>())
            advanceTimeBy(10_000)
            runCurrent()
            assertEquals(1, opened)
            assertTrue(isOpen)
        }

    @Test
    fun `is empty without a session`() =
        runTest {
            val hub = StreamHub(sessions = SessionProvider { null }, scope = backgroundScope)
            val received = mutableListOf<StreamEvent>()
            hub.events(key).collectInto(backgroundScope, received)
            runCurrent()
            assertEquals(emptyList(), received)
            assertEquals(0, opened)
        }

    @Test
    fun `a reopened session gets its own connection`() =
        runTest {
            val first = FakeAccountSession(account = key)
            val second = FakeAccountSession(account = key)
            val firstUpstream = MutableSharedFlow<StreamEvent>()
            val secondUpstream = MutableSharedFlow<StreamEvent>()
            first.streaming.events = { firstUpstream }
            second.streaming.events = { secondUpstream }
            var current = first
            val hub = StreamHub(sessions = { current }, scope = backgroundScope)
            val before = mutableListOf<StreamEvent>()
            val after = mutableListOf<StreamEvent>()
            hub.events(key).collectInto(backgroundScope, before)
            runCurrent()
            current = second
            hub.events(key).collectInto(backgroundScope, after)
            runCurrent()
            val newEvent = StreamEvent.PostDeleted("2")
            secondUpstream.emit(newEvent)
            runCurrent()
            assertEquals(emptyList(), before)
            assertEquals(listOf<StreamEvent>(newEvent), after)
            val oldEvent = StreamEvent.PostDeleted("1")
            firstUpstream.emit(oldEvent)
            runCurrent()
            assertEquals(listOf<StreamEvent>(oldEvent), before)
            assertEquals(listOf<StreamEvent>(newEvent), after)
            assertEquals(listOf("events"), first.streaming.calls)
            assertEquals(listOf("events"), second.streaming.calls)
        }

    @Test
    fun `keeps a separate connection for each account`() =
        runTest {
            val other = key.copy(userId = "2")
            val otherSession = FakeAccountSession(account = other)
            val hub =
                StreamHub(
                    sessions = { requested -> if (requested == key) session else otherSession },
                    scope = backgroundScope,
                )
            hub.events(key).collectInto(backgroundScope, mutableListOf<StreamEvent>())
            hub.events(other).collectInto(backgroundScope, mutableListOf<StreamEvent>())
            runCurrent()
            assertEquals(listOf("events"), session.streaming.calls)
            assertEquals(listOf("events"), otherSession.streaming.calls)
        }
}
