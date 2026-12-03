package zone.thewired.droid.feature.profile

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Rule
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.testing.FailureDiagnostics
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import zone.thewired.droid.core.ui.post.PostAction
import zone.thewired.droid.core.ui.richtext.RichLink
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** What the profile's view model does when a link in a post, the bio or a field is tapped. */
@OptIn(ExperimentalCoroutinesApi::class)
class ProfileViewModelLinksTest {
    @get:Rule
    val diagnostics = FailureDiagnostics()

    private val dispatcher = StandardTestDispatcher()
    private val key = SampleData.accountKey()
    private val session = FakeAccountSession(account = key)
    private val post = SampleData.post("1")
    private val mention = RichLink.Mention(url = "https://x/@lain", text = "@lain")

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun newViewModel(sessions: SessionProvider = SessionProvider { session }) =
        ProfileViewModel(account = key.storageKey, accountId = "7", sessions = sessions, log = diagnostics.log)

    /** Collects the view model's events as a screen would; the list grows as events arrive. */
    private fun TestScope.collectEvents(viewModel: ProfileViewModel): List<ProfileEvent> {
        val events = mutableListOf<ProfileEvent>()
        backgroundScope.launch { viewModel.events.collect { events += it } }
        runCurrent()
        return events
    }

    @Test
    fun `turns links of posts and of the bio into events`() =
        runTest(dispatcher) {
            session.search.resolveAccount = { Outcome.Success(post.author.copy(id = "9")) }
            val viewModel = newViewModel()
            val events = collectEvents(viewModel)
            val tag = RichLink.Hashtag(name = "wired", url = "https://x/tags/wired")
            viewModel.onPostAction(post, PostAction.OpenLink(tag))
            viewModel.onLinkClick(RichLink.Url(url = "https://example.com/a"))
            viewModel.onLinkClick(mention)
            runCurrent()
            assertEquals(
                listOf(
                    ProfileEvent.OpenHashtag("wired"),
                    ProfileEvent.OpenUrl("https://example.com/a"),
                    ProfileEvent.OpenProfile("9"),
                ),
                events,
            )
            assertEquals(listOf("resolveAccount https://x/@lain"), session.search.calls)
        }

    @Test
    fun `a bio mention the server does not know opens its page`() =
        runTest(dispatcher) {
            session.search.resolveAccount = { Outcome.Failure(SessionError.NotFound) }
            val viewModel = newViewModel()
            val events = collectEvents(viewModel)
            viewModel.onLinkClick(mention)
            runCurrent()
            assertEquals(listOf<ProfileEvent>(ProfileEvent.OpenUrl("https://x/@lain")), events)
        }

    @Test
    fun `a post mention that fails to resolve shows the error`() =
        runTest(dispatcher) {
            session.search.resolveAccount = { Outcome.Failure(SessionError.Network("down")) }
            val viewModel = newViewModel()
            val events = collectEvents(viewModel)
            viewModel.onPostAction(post, PostAction.OpenLink(mention))
            runCurrent()
            assertEquals(listOf<ProfileEvent>(ProfileEvent.ShowError(SessionError.Network("down"))), events)
        }

    @Test
    fun `a mention without a session shows signed out`() =
        runTest(dispatcher) {
            val viewModel = newViewModel(sessions = SessionProvider { null })
            val events = collectEvents(viewModel)
            viewModel.onLinkClick(mention)
            runCurrent()
            assertEquals(listOf<ProfileEvent>(ProfileEvent.ShowError(SessionError.Unauthorized)), events)
        }
}
