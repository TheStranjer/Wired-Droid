package zone.thewired.droid

import androidx.lifecycle.ProcessLifecycleOwner
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.data.refresh.RefreshSignal
import zone.thewired.droid.core.data.refresh.RefreshSignals
import zone.thewired.droid.core.data.refresh.ResumeWatch
import zone.thewired.droid.core.data.timeline.HomeMarkerSync
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import zone.thewired.droid.feature.autoscrobble.KeepListening
import zone.thewired.droid.place.ReadingPlaceSync
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class ResumeObserverTest {
    private val log = LogSink { _, _, _ -> }

    @Test
    fun `reports a return after a long stop`() =
        runTest {
            var now = Instant.fromEpochSeconds(1_700_000_000)
            val clock =
                object : Clock {
                    override fun now(): Instant = now
                }
            val signals = RefreshSignals(log)
            val sessions = SessionProvider { null }
            val markers = PlaceTestDoubles.markers(sessions, backgroundScope, log)
            val observer =
                ResumeObserver(
                    watch = ResumeWatch(signals, clock, log),
                    markers = markers,
                    places = places(sessions, markers, clock),
                    listeners = AutoScrobbleTestDoubles.FakeListenerRecovery(),
                    keeper = KeepListening {},
                    trainer = TrainerTestDoubles.trainer(backgroundScope, log),
                )
            val received = mutableListOf<RefreshSignal>()
            backgroundScope.launch(
                UnconfinedTestDispatcher(testScheduler),
            ) { signals.signals.collect { received += it } }

            observer.onStop(ProcessLifecycleOwner.get())
            now += 3.minutes
            observer.onStart(ProcessLifecycleOwner.get())

            assertEquals(listOf<RefreshSignal>(RefreshSignal.Resumed(3.minutes)), received)
        }

    @Test
    fun `writes the waiting reading place when the app goes to the background`() =
        runTest {
            val key = SampleData.accountKey()
            val session = FakeAccountSession(key, Capabilities(setOf(Capability.HomeMarker)))
            session.timelines.homeMarker = { Outcome.Success(null) }
            session.timelines.saveHomeMarker = { Outcome.Success(null) }
            val sessions = SessionProvider { session }
            val markers = PlaceTestDoubles.markers(sessions, backgroundScope, log)
            val observer =
                ResumeObserver(
                    watch = ResumeWatch(RefreshSignals(log), Clock.System, log),
                    markers = markers,
                    places = places(sessions, markers, Clock.System),
                    listeners = AutoScrobbleTestDoubles.FakeListenerRecovery(),
                    keeper = KeepListening {},
                    trainer = TrainerTestDoubles.trainer(backgroundScope, log),
                )
            markers.save(key, "7")
            runCurrent()

            observer.onStop(ProcessLifecycleOwner.get())
            runCurrent()

            assertEquals(listOf("homeMarker", "saveHomeMarker 7"), session.timelines.calls)
        }

    @Test
    fun `coming to the front checks for a place read elsewhere`() =
        runTest {
            val session = FakeAccountSession(SampleData.accountKey(), Capabilities(setOf(Capability.HomeMarker)))
            session.timelines.homeMarker = { Outcome.Success(null) }
            val sessions = SessionProvider { session }
            val markers = PlaceTestDoubles.markers(sessions, backgroundScope, log)
            val observer =
                ResumeObserver(
                    watch = ResumeWatch(RefreshSignals(log), Clock.System, log),
                    markers = markers,
                    places = places(sessions, markers, Clock.System),
                    listeners = AutoScrobbleTestDoubles.FakeListenerRecovery(),
                    keeper = KeepListening {},
                    trainer = TrainerTestDoubles.trainer(backgroundScope, log),
                )

            observer.onStart(ProcessLifecycleOwner.get())
            runCurrent()

            assertEquals(listOf("homeMarker"), session.timelines.calls)
        }

    @Test
    fun `only coming to the front checks the media listener`() =
        runTest {
            val sessions = SessionProvider { null }
            val markers = PlaceTestDoubles.markers(sessions, backgroundScope, log)
            val listeners = AutoScrobbleTestDoubles.FakeListenerRecovery()
            val observer =
                ResumeObserver(
                    watch = ResumeWatch(RefreshSignals(log), Clock.System, log),
                    markers = markers,
                    places = places(sessions, markers, Clock.System),
                    listeners = listeners,
                    keeper = KeepListening {},
                    trainer = TrainerTestDoubles.trainer(backgroundScope, log),
                )

            observer.onStop(ProcessLifecycleOwner.get())
            assertEquals(0, listeners.soonRechecks)

            observer.onStart(ProcessLifecycleOwner.get())
            assertEquals(1, listeners.soonRechecks)
        }

    @Test
    fun `only coming to the front syncs the keep-listening service`() =
        runTest {
            val sessions = SessionProvider { null }
            val markers = PlaceTestDoubles.markers(sessions, backgroundScope, log)
            var syncs = 0
            val observer =
                ResumeObserver(
                    watch = ResumeWatch(RefreshSignals(log), Clock.System, log),
                    markers = markers,
                    places = places(sessions, markers, Clock.System),
                    listeners = AutoScrobbleTestDoubles.FakeListenerRecovery(),
                    keeper = KeepListening { syncs++ },
                    trainer = TrainerTestDoubles.trainer(backgroundScope, log),
                )

            observer.onStop(ProcessLifecycleOwner.get())
            assertEquals(0, syncs)

            observer.onStart(ProcessLifecycleOwner.get())
            assertEquals(1, syncs)
        }

    @Test
    fun `coming to the front asks the trainer to train`() =
        runTest {
            val sessions = SessionProvider { null }
            val markers = PlaceTestDoubles.markers(sessions, backgroundScope, log)
            val impressions = TrainerTestDoubles.CountingImpressions()
            val observer =
                ResumeObserver(
                    watch = ResumeWatch(RefreshSignals(log), Clock.System, log),
                    markers = markers,
                    places = places(sessions, markers, Clock.System),
                    listeners = AutoScrobbleTestDoubles.FakeListenerRecovery(),
                    keeper = KeepListening {},
                    trainer = TrainerTestDoubles.trainer(backgroundScope, log, impressions),
                )

            observer.onStop(ProcessLifecycleOwner.get())
            runCurrent()
            assertEquals(0, impressions.prunes)

            observer.onStart(ProcessLifecycleOwner.get())
            runCurrent()
            assertEquals(1, impressions.prunes)
        }

    /** A check for a place read elsewhere that runs on this test's virtual time. */
    private fun TestScope.places(
        sessions: SessionProvider,
        markers: HomeMarkerSync,
        clock: Clock,
    ): ReadingPlaceSync =
        ReadingPlaceSync(
            sources = PlaceTestDoubles.sources(sessions, markers, backgroundScope),
            clock = clock,
            scope = backgroundScope,
            log = log,
        )
}
