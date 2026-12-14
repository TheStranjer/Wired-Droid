package zone.thewired.droid.feature.timeline.impressions

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import zone.thewired.droid.core.logging.LogLevel
import zone.thewired.droid.core.protocol.session.AccountSession
import zone.thewired.droid.core.protocol.session.ConnectedConsent
import zone.thewired.droid.core.protocol.session.ConnectedPreferences
import zone.thewired.droid.core.protocol.session.Impression
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.protocol.session.TimelineKind
import zone.thewired.droid.core.testing.FailureDiagnostics
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import zone.thewired.droid.core.ui.post.PostAction
import zone.thewired.droid.core.ui.richtext.RichLink
import zone.thewired.droid.feature.timeline.TimelineUiState
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

/** Tests when what a learning reader is shown gets sent, against virtual time. */
@OptIn(ExperimentalCoroutinesApi::class)
class ImpressionReporterTest {
    /** Prints the breadcrumbs of a failing test. */
    @get:Rule
    val diagnostics = FailureDiagnostics()

    /** The session the impressions are sent through. */
    private val session = FakeAccountSession(account = SampleData.accountKey())

    /** The batches the server was sent, in order. */
    private val batches = mutableListOf<List<Impression>>()

    /** The dwell kept on the phone, by post id, in order. */
    private val kept = mutableListOf<Pair<String, Long>>()

    /** The batches remembered as seen, in order. */
    private val seen = mutableListOf<List<Impression>>()

    /** What the screen shows; a learning reader on Connected unless a test says otherwise. */
    private val state = MutableStateFlow(shown())

    /** Has the server accept every batch. */
    @BeforeTest
    fun setUp() {
        acceptBatches()
    }

    /** Has the server accept every batch and keep it in [batches]. */
    private fun acceptBatches() {
        session.discovery.reportImpressions = { batch ->
            batches += batch
            Outcome.Success(batch.size)
        }
    }

    /** The screen on the timeline [kind] of a reader whose choice is [consent]. */
    private fun shown(
        kind: TimelineKind = TimelineKind.Connected,
        consent: ConnectedConsent? = ConnectedConsent.Learning,
    ) = TimelineUiState(kind = kind, connectedPreferences = ConnectedPreferences(consent = consent))

    /** A started reporter over [account], reading the test's virtual time. */
    private fun TestScope.newReporter(account: AccountSession? = session): ImpressionReporter {
        val virtualClock =
            object : Clock {
                /** The test scheduler's time. */
                override fun now(): Instant = Instant.fromEpochMilliseconds(testScheduler.currentTime)
            }
        val reporter =
            ImpressionReporter(
                state = state,
                session = CompletableDeferred(value = account),
                clock = virtualClock,
                scope = backgroundScope,
                debug = { diagnostics.log.log(LogLevel.Debug, "ImpressionReporterTest", it) },
                recordDevice = { postId, millis -> kept += postId to millis },
                recordSeen = { batch -> seen += batch },
            )
        reporter.start()
        runCurrent()
        return reporter
    }

    /** Lays out the posts [ids], each wholly on screen. */
    private fun ImpressionReporter.layout(vararg ids: String) {
        onLayout(ids.map { VisibleItem(it, 0, 100) }, 0, 1000)
    }

    /** Lets [duration] go by and runs what is due. */
    private fun TestScope.pass(duration: Duration) {
        advanceTimeBy(duration)
        runCurrent()
    }

    @Test
    fun `a learning reader's impressions are sent after a minute`() =
        runTest {
            val reporter = newReporter()
            reporter.layout("a")
            pass(2.seconds)
            reporter.layout()
            pass(57.seconds)
            assertEquals(emptyList(), batches)
            pass(1.seconds)
            assertEquals(listOf(listOf(Impression("a", 2000))), batches)
        }

    @Test
    fun `a post that stays on screen is sent again the next minute`() =
        runTest {
            val reporter = newReporter()
            reporter.layout("a")
            pass(1.minutes)
            pass(1.minutes)
            assertEquals(List(2) { listOf(Impression("a", 60_000)) }, batches)
        }

    @Test
    fun `nothing is measured with Connected off or not chosen`() =
        runTest {
            listOf(ConnectedConsent.Off, null).forEach { consent ->
                state.value = shown(consent = consent)
                val reporter = newReporter()
                reporter.layout("a")
                reporter.onAction(SampleData.post("a"), PostAction.OpenThread)
                pass(2.minutes)
                reporter.onForeground(false)
                runCurrent()
            }
            assertEquals(emptyList(), seen)
            assertEquals(emptyList(), kept)
            assertEquals(emptyList(), session.discovery.calls)
        }

    @Test
    fun `a connected reader's impressions are remembered as seen and go nowhere else`() =
        runTest {
            state.value = shown(consent = ConnectedConsent.Connected)
            val reporter = newReporter()
            reporter.layout("a")
            pass(1.minutes)
            assertEquals(listOf(listOf(Impression("a", 60_000))), seen)
            pass(2.seconds)
            reporter.onForeground(false)
            runCurrent()
            assertEquals(listOf(listOf(Impression("a", 60_000)), listOf(Impression("a", 2000))), seen)
            assertEquals(emptyList(), kept)
            assertEquals(emptyList(), session.discovery.calls)
        }

    @Test
    fun `a learning reader's impressions are remembered as seen and sent`() =
        runTest {
            val reporter = newReporter()
            reporter.layout("a")
            pass(2.seconds)
            reporter.onForeground(false)
            runCurrent()
            assertEquals(listOf(listOf(Impression("a", 2000))), seen)
            assertEquals(listOf(listOf(Impression("a", 2000))), batches)
            assertEquals(emptyList(), kept)
        }

    @Test
    fun `what a connected reader saw is never sent once they let the server learn`() =
        runTest {
            state.value = shown(consent = ConnectedConsent.Connected)
            val reporter = newReporter()
            reporter.layout("a")
            pass(2.seconds)
            reporter.layout("b")
            pass(100.milliseconds)
            reporter.onAction(SampleData.post("c"), PostAction.OpenThread)
            state.value = shown()
            runCurrent()
            assertEquals(listOf(listOf(Impression("a", 2000))), seen)
            reporter.layout("b", "c")
            pass(1.seconds)
            reporter.onForeground(false)
            runCurrent()
            assertEquals(listOf(listOf(Impression("b", 1000), Impression("c", 1000))), batches)
            assertEquals(emptyList(), kept)
        }

    @Test
    fun `what a connected reader saw is not learned from once the phone ranks for them`() =
        runTest {
            state.value = shown(consent = ConnectedConsent.Connected)
            val reporter = newReporter()
            reporter.layout("a")
            pass(2.seconds)
            state.value = shown(consent = ConnectedConsent.Device)
            runCurrent()
            assertEquals(listOf(listOf(Impression("a", 2000))), seen)
            assertEquals(emptyList(), kept)
        }

    @Test
    fun `a device reader's impressions stay on the phone`() =
        runTest {
            state.value = shown(consent = ConnectedConsent.Device)
            val reporter = newReporter()
            reporter.layout("a")
            reporter.onAction(SampleData.post("a"), PostAction.OpenThread)
            pass(2.seconds)
            reporter.layout()
            pass(58.seconds)
            assertEquals(listOf("a" to 2000L), kept)
            reporter.layout("b")
            pass(1.seconds)
            reporter.onForeground(false)
            runCurrent()
            assertEquals(listOf("a" to 2000L, "b" to 1000L), kept)
            assertEquals(listOf("a", "b"), seen.flatten().map { it.postId })
            assertEquals(emptyList(), session.discovery.calls)
        }

    @Test
    fun `a device reader's impressions are measured on Connected only`() =
        runTest {
            state.value = shown(kind = TimelineKind.Home, consent = ConnectedConsent.Device)
            val reporter = newReporter()
            reporter.layout("a")
            pass(2.minutes)
            reporter.onForeground(false)
            runCurrent()
            assertEquals(emptyList(), kept)
            assertEquals(emptyList(), session.discovery.calls)
        }

    @Test
    fun `what the phone measured is never sent once the reader lets the server learn`() =
        runTest {
            state.value = shown(consent = ConnectedConsent.Device)
            val reporter = newReporter()
            reporter.layout("a")
            pass(2.seconds)
            reporter.layout("b")
            pass(100.milliseconds)
            state.value = shown()
            runCurrent()
            assertEquals(listOf("a" to 2000L), kept)
            pass(1.seconds)
            reporter.onForeground(false)
            runCurrent()
            assertEquals(listOf(listOf(Impression("b", 1000))), batches)
        }

    @Test
    fun `what the phone measured is kept when the reader turns Connected off`() =
        runTest {
            state.value = shown(consent = ConnectedConsent.Device)
            val reporter = newReporter()
            reporter.layout("a")
            pass(2.seconds)
            state.value = shown(consent = ConnectedConsent.Off)
            runCurrent()
            assertEquals(listOf("a" to 2000L), kept)
            assertEquals(listOf(listOf(Impression("a", 2000))), seen)
            assertEquals(emptyList(), session.discovery.calls)
        }

    @Test
    fun `nothing is measured on other timelines`() =
        runTest {
            state.value = shown(kind = TimelineKind.Home)
            val reporter = newReporter()
            reporter.layout("a")
            reporter.onAction(SampleData.post("a"), PostAction.OpenThread)
            pass(2.minutes)
            reporter.onForeground(false)
            runCurrent()
            assertEquals(emptyList(), session.discovery.calls)
        }

    @Test
    fun `going to the background sends what was measured`() =
        runTest {
            val reporter = newReporter()
            reporter.layout("a")
            pass(2.seconds)
            reporter.onForeground(false)
            runCurrent()
            assertEquals(listOf(listOf(Impression("a", 2000))), batches)
            pass(10.seconds)
            reporter.onForeground(true)
            pass(1.seconds)
            reporter.onForeground(false)
            runCurrent()
            assertEquals(listOf(listOf(Impression("a", 2000)), listOf(Impression("a", 1000))), batches)
        }

    @Test
    fun `leaving Connected sends what was measured there`() =
        runTest {
            val reporter = newReporter()
            reporter.layout("a")
            pass(2.seconds)
            state.value = shown(kind = TimelineKind.Home)
            runCurrent()
            assertEquals(listOf(listOf(Impression("a", 2000))), batches)
            pass(3.minutes)
            assertEquals(1, batches.size)
        }

    @Test
    fun `what was measured is dropped when the reader stops learning`() =
        runTest {
            val reporter = newReporter()
            reporter.layout("a")
            pass(2.seconds)
            state.value = shown(consent = ConnectedConsent.Connected)
            runCurrent()
            pass(2.minutes)
            val ids =
                seen
                    .asSequence()
                    .flatten()
                    .map { it.postId }
                    .distinct()
                    .toList()
            assertEquals(listOf("a"), ids)
            assertEquals(emptyList(), session.discovery.calls)
        }

    @Test
    fun `opening a post's thread, media, author or link goes with its impression`() =
        runTest {
            val reporter = newReporter()
            reporter.layout("a", "b", "c", "d")
            val author = SampleData.post("c").author
            val link = RichLink.Url("https://x.example/p")
            reporter.onAction(SampleData.post("a"), PostAction.OpenThread)
            reporter.onAction(SampleData.post("b"), PostAction.OpenMedia(0))
            reporter.onAction(SampleData.post("c"), PostAction.OpenAuthor(author))
            reporter.onAction(SampleData.post("d"), PostAction.OpenLink(link))
            pass(2.seconds)
            reporter.onForeground(false)
            runCurrent()
            val expected =
                listOf(
                    Impression("a", 2000, isThreadOpened = true),
                    Impression("b", 2000, isMediaOpened = true),
                    Impression("c", 2000, isProfileOpened = true),
                    Impression("d", 2000, isLinkOpened = true),
                )
            assertEquals(listOf(expected), batches)
        }

    @Test
    fun `other actions open nothing`() =
        runTest {
            val reporter = newReporter()
            reporter.layout("a")
            reporter.onAction(SampleData.post("a"), PostAction.ToggleFavourite)
            pass(2.seconds)
            reporter.onForeground(false)
            runCurrent()
            assertEquals(listOf(listOf(Impression("a", 2000))), batches)
        }

    @Test
    fun `a failed send is dropped`() =
        runTest {
            session.discovery.reportImpressions = { batch ->
                batches += batch
                Outcome.Failure(SessionError.Forbidden)
            }
            val reporter = newReporter()
            reporter.layout("a")
            pass(1.minutes)
            acceptBatches()
            reporter.layout("b")
            pass(1.minutes)
            assertEquals(listOf(listOf(Impression("a", 60_000)), listOf(Impression("b", 60_000))), batches)
        }

    @Test
    fun `nothing to send makes no call`() =
        runTest {
            val reporter = newReporter()
            reporter.layout()
            pass(2.minutes)
            reporter.onForeground(false)
            runCurrent()
            assertEquals(emptyList(), session.discovery.calls)
        }

    @Test
    fun `without a session nothing is sent`() =
        runTest {
            val reporter = newReporter(account = null)
            reporter.layout("a")
            pass(1.minutes)
            assertEquals(emptyList(), session.discovery.calls)
        }
}
