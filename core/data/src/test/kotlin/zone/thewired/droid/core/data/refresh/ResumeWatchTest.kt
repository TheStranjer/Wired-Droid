package zone.thewired.droid.core.data.refresh

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import zone.thewired.droid.core.testing.FailureDiagnostics
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class ResumeWatchTest {
    @get:Rule
    val diagnostics = FailureDiagnostics()

    private val clock = FakeClock()
    private val signals = RefreshSignals(diagnostics.log)
    private val watch = ResumeWatch(signals, clock, diagnostics.log)

    @Test
    fun `signals a return after two minutes away`() =
        runTest {
            val received = collectSignals()

            watch.onBackground()
            clock.instant += 2.minutes
            watch.onForeground()

            assertEquals(listOf<RefreshSignal>(RefreshSignal.Resumed(2.minutes)), received)
        }

    @Test
    fun `stays quiet after a short absence`() =
        runTest {
            val received = collectSignals()

            watch.onBackground()
            clock.instant += 119.seconds
            watch.onForeground()

            assertEquals(emptyList<RefreshSignal>(), received)
        }

    @Test
    fun `stays quiet on the first start`() =
        runTest {
            val received = collectSignals()

            watch.onForeground()

            assertEquals(emptyList<RefreshSignal>(), received)
        }

    @Test
    fun `counts each absence once`() =
        runTest {
            val received = collectSignals()

            watch.onBackground()
            clock.instant += 5.minutes
            watch.onForeground()
            watch.onForeground()

            assertEquals(listOf<RefreshSignal>(RefreshSignal.Resumed(5.minutes)), received)
        }

    /** Every signal sent from now on, as it arrives. */
    private fun TestScope.collectSignals(): List<RefreshSignal> {
        val received = mutableListOf<RefreshSignal>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { signals.signals.collect { received += it } }
        return received
    }

    /** A clock that shows whatever time the test sets. */
    private class FakeClock : Clock {
        var instant: Instant = Instant.fromEpochSeconds(1_700_000_000)

        override fun now(): Instant = instant
    }
}
