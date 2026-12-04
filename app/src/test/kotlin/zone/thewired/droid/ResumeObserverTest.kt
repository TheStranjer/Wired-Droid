package zone.thewired.droid

import androidx.lifecycle.ProcessLifecycleOwner
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import zone.thewired.droid.core.data.refresh.RefreshSignal
import zone.thewired.droid.core.data.refresh.RefreshSignals
import zone.thewired.droid.core.data.refresh.ResumeWatch
import zone.thewired.droid.core.logging.LogSink
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class ResumeObserverTest {
    @Test
    fun `reports a return after a long stop`() =
        runTest {
            var now = Instant.fromEpochSeconds(1_700_000_000)
            val clock =
                object : Clock {
                    override fun now(): Instant = now
                }
            val log = LogSink { _, _, _ -> }
            val signals = RefreshSignals(log)
            val observer = ResumeObserver(ResumeWatch(signals, clock, log))
            val received = mutableListOf<RefreshSignal>()
            backgroundScope.launch(
                UnconfinedTestDispatcher(testScheduler),
            ) { signals.signals.collect { received += it } }

            observer.onStop(ProcessLifecycleOwner.get())
            now += 3.minutes
            observer.onStart(ProcessLifecycleOwner.get())

            assertEquals(listOf<RefreshSignal>(RefreshSignal.Resumed(3.minutes)), received)
        }
}
