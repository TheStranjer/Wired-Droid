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
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Rule
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.data.notifications.UnreadNotifications
import zone.thewired.droid.core.data.streaming.StreamHub
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.protocol.session.StreamEvent
import zone.thewired.droid.core.testing.FailureDiagnostics
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import zone.thewired.droid.core.ui.post.PostAction
import zone.thewired.droid.core.ui.richtext.RichLink
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** What the notifications' view model does when a link in a post is tapped. */
@OptIn(ExperimentalCoroutinesApi::class)
class NotificationsViewModelLinksTest {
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
        session.streaming.events = { MutableSharedFlow<StreamEvent>() }
    }

    @AfterTest
    fun tearDown() {
        hubScope.cancel()
        Dispatchers.resetMain()
    }

    private fun newViewModel(sessions: SessionProvider = SessionProvider { session }): NotificationsViewModel {
        val hub = StreamHub(sessions = sessions, scope = hubScope)
        return NotificationsViewModel(
            account = key.storageKey,
            sessions = sessions,
            hub = hub,
            unread = UnreadNotifications(sessions = sessions, hub = hub, log = diagnostics.log),
            log = diagnostics.log,
        )
    }

    /** Collects the view model's events as a screen would; the list grows as events arrive. */
    private fun TestScope.collectEvents(viewModel: NotificationsViewModel): List<NotificationsEvent> {
        val events = mutableListOf<NotificationsEvent>()
        backgroundScope.launch { viewModel.events.collect { events += it } }
        runCurrent()
        return events
    }

    /** The events that a tap on the mention of `@lain` gives. */
    private fun TestScope.tapMention(viewModel: NotificationsViewModel): List<NotificationsEvent> {
        val events = collectEvents(viewModel)
        viewModel.onPostAction(post, PostAction.OpenLink(mention))
        runCurrent()
        return events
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
                    NotificationsEvent.OpenHashtag("wired"),
                    NotificationsEvent.OpenUrl("https://example.com/a"),
                    NotificationsEvent.OpenProfile("9"),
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
            assertEquals(listOf<NotificationsEvent>(NotificationsEvent.OpenUrl("https://x/@lain")), events)
        }

    @Test
    fun `a mention that fails to resolve shows the error`() =
        runTest(dispatcher) {
            session.search.resolveAccount = { Outcome.Failure(SessionError.Network("down")) }
            val events = tapMention(newViewModel())
            val expected = NotificationsEvent.ShowError(SessionError.Network("down"))
            assertEquals(listOf<NotificationsEvent>(expected), events)
        }

    @Test
    fun `a mention without a session shows signed out`() =
        runTest(dispatcher) {
            val events = tapMention(newViewModel(sessions = SessionProvider { null }))
            val expected = NotificationsEvent.ShowError(SessionError.Unauthorized)
            assertEquals(listOf<NotificationsEvent>(expected), events)
        }
}
