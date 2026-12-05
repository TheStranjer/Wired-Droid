package zone.thewired.droid.feature.notifications

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Rule
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.data.interactions.PostStore
import zone.thewired.droid.core.data.notifications.UnreadNotifications
import zone.thewired.droid.core.data.refresh.RefreshSignal
import zone.thewired.droid.core.data.refresh.RefreshSignals
import zone.thewired.droid.core.data.streaming.StreamHub
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.NotificationType
import zone.thewired.droid.core.protocol.session.StreamEvent
import zone.thewired.droid.core.testing.FailureDiagnostics
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.minutes

/** The live updates of [NotificationsViewModel]: the count of new notifications and the automatic refreshes. */
@OptIn(ExperimentalCoroutinesApi::class)
class NotificationsViewModelLiveTest {
    @get:Rule
    val diagnostics = FailureDiagnostics()

    private val dispatcher = StandardTestDispatcher()
    private val key = SampleData.accountKey()
    private val session = FakeAccountSession(account = key)
    private val first = SampleData.post("1")
    private val stream = MutableSharedFlow<StreamEvent>()
    private val hubScope = CoroutineScope(SupervisorJob() + dispatcher)
    private val mention = NotificationFixtures.notification(NotificationType.Mention, id = "n1", post = first)
    private val boost = NotificationFixtures.notification(NotificationType.Boost, id = "n3", post = null)

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        session.streaming.events = { stream }
    }

    @AfterTest
    fun tearDown() {
        hubScope.cancel()
        Dispatchers.resetMain()
    }

    private fun newViewModel(
        account: String = key.storageKey,
        log: LogSink = diagnostics.log,
        signals: RefreshSignals = RefreshSignals(log),
    ): NotificationsViewModel {
        val sessions = SessionProvider { session }
        val hub = StreamHub(sessions = sessions, scope = hubScope)
        return NotificationsViewModel(
            account = account,
            sessions = sessions,
            hub = hub,
            unread = UnreadNotifications(sessions = sessions, hub = hub, log = log),
            store = PostStore(sessions = sessions, scope = hubScope, log = log),
            signals = signals,
            log = log,
        )
    }

    /** Collects the automatic refresh requests as a screen would; the list grows as they arrive. */
    private fun TestScope.collectAutoRefreshes(viewModel: NotificationsViewModel): List<Unit> {
        val refreshes = mutableListOf<Unit>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.autoRefreshes.collect { refreshes += it }
        }
        runCurrent()
        return refreshes
    }

    @Test
    fun `counts the notifications that arrive live`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            runCurrent()
            assertEquals(0, viewModel.state.value.newCount)
            stream.emit(StreamEvent.NewNotification(mention))
            stream.emit(StreamEvent.PostDeleted("1"))
            stream.emit(StreamEvent.NewNotification(boost))
            runCurrent()
            assertEquals(2, viewModel.state.value.newCount)
        }

    @Test
    fun `resets the count and asks for a refresh when the new notifications are shown`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            val refreshes = mutableListOf<Unit>()
            backgroundScope.launch { viewModel.refreshRequests.collect { refreshes += it } }
            runCurrent()
            stream.emit(StreamEvent.NewNotification(mention))
            runCurrent()
            viewModel.showNew()
            runCurrent()
            assertEquals(0, viewModel.state.value.newCount)
            assertEquals(1, refreshes.size)
        }

    @Test
    fun `asks for a refresh when the app comes back`() =
        runTest(dispatcher) {
            val lines = mutableListOf<String>()
            val signals = RefreshSignals(diagnostics.log)
            val log = LogSink { _, _, message -> lines += message }
            val refreshes = collectAutoRefreshes(newViewModel(log = log, signals = signals))
            signals.emit(RefreshSignal.Resumed(awayFor = 5.minutes))
            runCurrent()
            assertEquals(1, refreshes.size)
            assertEquals(1, lines.count { it == "auto refresh requested (resumed after 300s)" })
        }

    @Test
    fun `asks for a refresh when the account's stream reconnects`() =
        runTest(dispatcher) {
            val signals = RefreshSignals(diagnostics.log)
            val refreshes = collectAutoRefreshes(newViewModel(signals = signals))
            signals.emit(RefreshSignal.StreamReconnected(account = key))
            runCurrent()
            assertEquals(1, refreshes.size)
        }

    @Test
    fun `ignores another account's reconnect and published posts`() =
        runTest(dispatcher) {
            val signals = RefreshSignals(diagnostics.log)
            val refreshes = collectAutoRefreshes(newViewModel(signals = signals))
            signals.emit(RefreshSignal.StreamReconnected(account = key.copy(userId = "2")))
            signals.emit(RefreshSignal.PostPublished(account = key, post = first))
            runCurrent()
            assertEquals(emptyList(), refreshes)
        }

    @Test
    fun `forgets the new count when a refresh starts`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            runCurrent()
            stream.emit(StreamEvent.NewNotification(mention))
            runCurrent()
            assertEquals(1, viewModel.state.value.newCount)
            viewModel.onRefreshStarted()
            assertEquals(0, viewModel.state.value.newCount)
        }

    @Test
    fun `does not listen for live updates without a valid account`() =
        runTest(dispatcher) {
            newViewModel(account = "garbage").run { runCurrent() }
            assertEquals(emptyList(), session.streaming.calls)
        }
}
