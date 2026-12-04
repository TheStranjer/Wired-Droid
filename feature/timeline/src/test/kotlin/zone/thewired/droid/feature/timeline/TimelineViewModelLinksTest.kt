package zone.thewired.droid.feature.timeline

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Rule
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.data.streaming.StreamHub
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.protocol.session.TimelineKind
import zone.thewired.droid.core.testing.FailureDiagnostics
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import zone.thewired.droid.core.ui.post.PostAction
import zone.thewired.droid.core.ui.post.PostMenuAction
import zone.thewired.droid.core.ui.richtext.RichLink
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** What the timeline's view model does when a link in a post is tapped. */
@OptIn(ExperimentalCoroutinesApi::class)
class TimelineViewModelLinksTest {
    @get:Rule
    val diagnostics = FailureDiagnostics()

    private val dispatcher = StandardTestDispatcher()
    private val key = SampleData.accountKey()
    private val session = FakeAccountSession(account = key)
    private val post = SampleData.post("1")
    private val mention = RichLink.Mention(url = "https://x/@lain", text = "@lain")
    private val hubScope = CoroutineScope(SupervisorJob() + dispatcher)

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @AfterTest
    fun tearDown() {
        hubScope.cancel()
        Dispatchers.resetMain()
    }

    private fun newViewModel(sessions: SessionProvider = SessionProvider { session }) =
        TimelineViewModel(
            account = key.storageKey,
            initialKind = TimelineKind.Home,
            sessions = sessions,
            hub = StreamHub(sessions = sessions, scope = hubScope),
            log = diagnostics.log,
        )

    /** Collects the view model's events as a screen would; the list grows as events arrive. */
    private fun TestScope.collectEvents(viewModel: TimelineViewModel): List<TimelineEvent> {
        val events = mutableListOf<TimelineEvent>()
        backgroundScope.launch { viewModel.events.collect { events += it } }
        runCurrent()
        return events
    }

    /** The events that a tap on the mention of `@lain` gives. */
    private fun TestScope.tapMention(viewModel: TimelineViewModel): List<TimelineEvent> {
        val events = collectEvents(viewModel)
        viewModel.onPostAction(post, PostAction.OpenLink(mention))
        runCurrent()
        return events
    }

    @Test
    fun `says a menu action is unsupported here`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            val events = collectEvents(viewModel)
            viewModel.onPostAction(post, PostMenuAction.Delete)
            runCurrent()
            val expected = TimelineEvent.ShowError(SessionError.Unsupported(capability = null))
            assertEquals(listOf<TimelineEvent>(expected), events)
        }

    @Test
    fun `turns links into events`() =
        runTest(dispatcher) {
            session.search.resolveAccount = { Outcome.Success(post.author.copy(id = "9")) }
            val viewModel = newViewModel()
            val events = collectEvents(viewModel)
            val tag = RichLink.Hashtag(name = "wired", url = "https://x/tags/wired")
            viewModel.onPostAction(post, PostAction.OpenLink(tag))
            viewModel.onPostAction(post, PostAction.OpenLink(RichLink.Url(url = "https://example.com/a")))
            viewModel.onPostAction(post, PostAction.OpenLink(mention))
            runCurrent()
            assertEquals(
                listOf(
                    TimelineEvent.OpenHashtag("wired"),
                    TimelineEvent.OpenUrl("https://example.com/a"),
                    TimelineEvent.OpenProfile("9"),
                ),
                events,
            )
            assertEquals(listOf("resolveAccount https://x/@lain"), session.search.calls)
        }

    @Test
    fun `a mention the server does not know opens its page`() =
        runTest(dispatcher) {
            session.search.resolveAccount = { Outcome.Failure(SessionError.NotFound) }
            val events = tapMention(newViewModel())
            assertEquals(listOf<TimelineEvent>(TimelineEvent.OpenUrl("https://x/@lain")), events)
        }

    @Test
    fun `a mention that fails to resolve shows the error`() =
        runTest(dispatcher) {
            session.search.resolveAccount = { Outcome.Failure(SessionError.Network("down")) }
            val events = tapMention(newViewModel())
            assertEquals(listOf<TimelineEvent>(TimelineEvent.ShowError(SessionError.Network("down"))), events)
        }

    @Test
    fun `a mention without a session shows signed out`() =
        runTest(dispatcher) {
            val events = tapMention(newViewModel(sessions = SessionProvider { null }))
            assertEquals(listOf<TimelineEvent>(TimelineEvent.ShowError(SessionError.Unauthorized)), events)
        }
}
