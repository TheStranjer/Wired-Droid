package zone.thewired.droid.core.data.refresh

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.testing.FailureDiagnostics
import zone.thewired.droid.core.testing.SampleData
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.minutes

@OptIn(ExperimentalCoroutinesApi::class)
class RefreshSignalsTest {
    @get:Rule
    val diagnostics = FailureDiagnostics()

    @Test
    fun `delivers a signal to every collector`() =
        runTest {
            val signals = RefreshSignals(diagnostics.log)
            val first = mutableListOf<RefreshSignal>()
            val second = mutableListOf<RefreshSignal>()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { signals.signals.collect { first += it } }
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { signals.signals.collect { second += it } }

            signals.emit(RefreshSignal.Resumed(3.minutes))

            assertEquals(listOf<RefreshSignal>(RefreshSignal.Resumed(3.minutes)), first)
            assertEquals(listOf<RefreshSignal>(RefreshSignal.Resumed(3.minutes)), second)
        }

    @Test
    fun `drops nothing a collector is slow to take`() =
        runTest {
            val signals = RefreshSignals(diagnostics.log)
            val received = mutableListOf<RefreshSignal>()
            // A queued collector, unlike an unconfined one, takes nothing until the scheduler runs it.
            backgroundScope.launch { signals.signals.collect { received += it } }
            runCurrent()
            val sent = (1..3).map { RefreshSignal.Resumed(it.minutes) }

            sent.forEach(signals::emit)
            assertEquals(emptyList<RefreshSignal>(), received)
            runCurrent()

            assertEquals<List<RefreshSignal>>(sent, received)
        }

    @Test
    fun `logs a published post by id only`() {
        val messages = mutableListOf<String>()
        val signals = RefreshSignals(LogSink { _, _, message -> messages += message })
        val post = SampleData.post(id = "p42").copy(content = "<p>private words</p>")

        signals.emit(RefreshSignal.PostPublished(SampleData.accountKey(), post))

        assertEquals(listOf("signal: post published (p42)"), messages)
    }

    @Test
    fun `logs a reconnected stream by its server`() {
        val messages = mutableListOf<String>()
        val signals = RefreshSignals(LogSink { _, _, message -> messages += message })

        signals.emit(RefreshSignal.StreamReconnected(SampleData.accountKey()))

        assertEquals(listOf("signal: stream reconnected (https://example.com)"), messages)
    }
}
