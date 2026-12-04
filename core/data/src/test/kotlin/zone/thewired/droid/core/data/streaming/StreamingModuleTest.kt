package zone.thewired.droid.core.data.streaming

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.data.refresh.RefreshSignal
import zone.thewired.droid.core.data.refresh.RefreshSignals
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.protocol.session.StreamEvent
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class StreamingModuleTest {
    @Test
    fun `provides a hub that is empty for an account without a session`() =
        runTest {
            val hub =
                StreamingModule.streamHub(
                    sessions = SessionProvider { null },
                    scope = backgroundScope,
                    signals = RefreshSignals(LogSink { _, _, _ -> }),
                )
            val received = mutableListOf<StreamEvent>()
            backgroundScope.launch { hub.events(SampleData.accountKey()).collect { received += it } }
            runCurrent()
            assertEquals(emptyList(), received)
        }

    @Test
    fun `provides a hub that announces reconnections to the app's signals`() =
        runTest {
            val key = SampleData.accountKey()
            val session = FakeAccountSession(account = key)
            session.streaming.events = { flowOf(StreamEvent.Reconnected) }
            val signals = RefreshSignals(LogSink { _, _, _ -> })
            val announced = mutableListOf<RefreshSignal>()
            backgroundScope.launch(
                UnconfinedTestDispatcher(testScheduler),
            ) { signals.signals.collect { announced += it } }
            val hub =
                StreamingModule.streamHub(sessions = { session }, scope = backgroundScope, signals = signals)

            backgroundScope.launch { hub.events(key).collect {} }
            runCurrent()

            assertEquals(listOf<RefreshSignal>(RefreshSignal.StreamReconnected(key)), announced)
        }
}
