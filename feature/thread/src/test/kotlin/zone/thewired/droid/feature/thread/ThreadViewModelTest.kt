package zone.thewired.droid.feature.thread

import kotlinx.coroutines.CompletableDeferred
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
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.EngagementKind
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.PostThread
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
import kotlin.test.assertIs

@OptIn(ExperimentalCoroutinesApi::class)
class ThreadViewModelTest {
    @get:Rule
    val diagnostics = FailureDiagnostics()

    private val dispatcher = StandardTestDispatcher()
    private val key = SampleData.accountKey()
    private val session = FakeAccountSession(account = key)
    private val ancestor = SampleData.post("1")
    private val focus = SampleData.post("2").copy(replyToId = "1")
    private val reply = SampleData.post("3").copy(replyToId = "2")
    private val thread = PostThread(ancestors = listOf(ancestor), focus = focus, descendants = listOf(reply))

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        session.timelines.thread = { Outcome.Success(thread) }
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun newViewModel(
        sessions: SessionProvider = SessionProvider { session },
        account: String = key.storageKey,
        log: LogSink = diagnostics.log,
    ) = ThreadViewModel(account = account, postId = "2", sessions = sessions, log = log)

    /** Collects the view model's events as a screen would; the list grows as events arrive. */
    private fun TestScope.collectEvents(viewModel: ThreadViewModel): List<ThreadEvent> {
        val events = mutableListOf<ThreadEvent>()
        backgroundScope.launch { viewModel.events.collect { events += it } }
        runCurrent()
        return events
    }

    /** The thread the view model shows, which must be loaded. */
    private fun ThreadViewModel.shown(): PostThread = assertIs<ThreadUiState.Loaded>(state.value).thread

    /** Every post of the thread the view model shows, in reading order. */
    private fun ThreadViewModel.shownPosts(): List<Post> = shown().let { it.ancestors + it.focus + it.descendants }

    /** The post [id] of the thread the view model shows. */
    private fun ThreadViewModel.shownPost(id: String): Post = shownPosts().first { it.id == id }

    @Test
    fun `loads the thread when it is created`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            assertEquals(ThreadUiState.Loading, viewModel.state.value)
            runCurrent()
            assertEquals(ThreadUiState.Loaded(thread), viewModel.state.value)
            assertEquals(listOf("thread 2"), session.timelines.calls)
        }

    @Test
    fun `leaves breadcrumbs for a load and a failure`() =
        runTest(dispatcher) {
            val lines = mutableListOf<String>()
            val sink = LogSink { _, _, message -> lines += message }
            val viewModel = newViewModel(log = sink)
            runCurrent()
            session.timelines.thread = { Outcome.Failure(SessionError.NotFound) }
            viewModel.retry()
            runCurrent()
            assertEquals(
                listOf(
                    "load requested (2)",
                    "thread arrived: 3 posts",
                    "load requested (2)",
                    "load failed: ${SessionError.NotFound}",
                ),
                lines,
            )
        }

    @Test
    fun `fails with the error the server answered`() =
        runTest(dispatcher) {
            session.timelines.thread = { Outcome.Failure(SessionError.NotFound) }
            val viewModel = newViewModel()
            runCurrent()
            assertEquals(ThreadUiState.Failed(SessionError.NotFound), viewModel.state.value)
        }

    @Test
    fun `fails as unauthorized when the account has no session`() =
        runTest(dispatcher) {
            val viewModel = newViewModel(sessions = SessionProvider { null })
            runCurrent()
            assertEquals(ThreadUiState.Failed(SessionError.Unauthorized), viewModel.state.value)
            assertEquals(emptyList(), session.timelines.calls)
        }

    @Test
    fun `fails as unauthorized when the account key is malformed`() =
        runTest(dispatcher) {
            val viewModel = newViewModel(account = "garbage")
            runCurrent()
            assertEquals(ThreadUiState.Failed(SessionError.Unauthorized), viewModel.state.value)
        }

    @Test
    fun `loads again after a failure when asked to retry`() =
        runTest(dispatcher) {
            session.timelines.thread = { Outcome.Failure(SessionError.Network(detail = "offline")) }
            val viewModel = newViewModel()
            runCurrent()
            assertEquals(ThreadUiState.Failed(SessionError.Network(detail = "offline")), viewModel.state.value)
            session.timelines.thread = { Outcome.Success(thread) }
            viewModel.retry()
            runCurrent()
            assertEquals(ThreadUiState.Loaded(thread), viewModel.state.value)
            assertEquals(listOf("thread 2", "thread 2"), session.timelines.calls)
        }

    @Test
    fun `shows the loading state again while a retry is under way`() =
        runTest(dispatcher) {
            session.timelines.thread = { Outcome.Failure(SessionError.NotFound) }
            val viewModel = newViewModel()
            runCurrent()
            val gate = CompletableDeferred<Outcome<PostThread>>()
            session.timelines.thread = { gate.await() }
            viewModel.retry()
            runCurrent()
            assertEquals(ThreadUiState.Loading, viewModel.state.value)
            gate.complete(Outcome.Success(thread))
            runCurrent()
            assertEquals(ThreadUiState.Loaded(thread), viewModel.state.value)
        }

    @Test
    fun `ignores a retry while the thread is loading`() =
        runTest(dispatcher) {
            val gate = CompletableDeferred<Outcome<PostThread>>()
            session.timelines.thread = { gate.await() }
            val viewModel = newViewModel()
            runCurrent()
            viewModel.retry()
            runCurrent()
            assertEquals(listOf("thread 2"), session.timelines.calls)
            gate.complete(Outcome.Success(thread))
            runCurrent()
            assertEquals(ThreadUiState.Loaded(thread), viewModel.state.value)
        }

    @Test
    fun `shows a favourite at once on every part of the thread`() =
        runTest(dispatcher) {
            session.interactions.setFavourite = { id, favourite ->
                Outcome.Success(listOf(ancestor, focus, reply).first { it.id == id }.copy(isFavourited = favourite))
            }
            val viewModel = newViewModel()
            runCurrent()
            viewModel.onPostAction(ancestor, PostAction.ToggleFavourite)
            viewModel.onPostAction(focus, PostAction.ToggleFavourite)
            viewModel.onPostAction(reply, PostAction.ToggleFavourite)
            runCurrent()
            assertEquals(listOf(true, true, true), viewModel.shownPosts().map { it.isFavourited })
            assertEquals(
                listOf("setFavourite 1 true", "setFavourite 2 true", "setFavourite 3 true"),
                session.interactions.calls,
            )
        }

    @Test
    fun `boosts and bookmarks through the interactions`() =
        runTest(dispatcher) {
            session.interactions.setBoost = { _, boost -> Outcome.Success(focus.copy(isBoosted = boost)) }
            session.interactions.setBookmark = { _, bookmark -> Outcome.Success(reply.copy(isBookmarked = bookmark)) }
            val viewModel = newViewModel()
            runCurrent()
            viewModel.onPostAction(focus, PostAction.ToggleBoost)
            viewModel.onPostAction(reply, PostAction.ToggleBookmark)
            runCurrent()
            assertEquals(listOf("setBoost 2 true", "setBookmark 3 true"), session.interactions.calls)
            assertEquals(true, viewModel.shownPost("2").isBoosted)
            assertEquals(true, viewModel.shownPost("3").isBookmarked)
        }

    @Test
    fun `reacts to a post through the interactions`() =
        runTest(dispatcher) {
            session.interactions.setReaction = { _, _, _ -> Outcome.Success(focus) }
            val viewModel = newViewModel()
            runCurrent()
            viewModel.onPostAction(focus, PostAction.ToggleReaction("👍", null))
            runCurrent()
            assertEquals(listOf("setReaction 2 👍 true"), session.interactions.calls)
        }

    @Test
    fun `reports a failed toggle and puts the post back`() =
        runTest(dispatcher) {
            session.interactions.setFavourite = { _, _ -> Outcome.Failure(SessionError.NotFound) }
            val viewModel = newViewModel()
            val events = collectEvents(viewModel)
            viewModel.onPostAction(focus, PostAction.ToggleFavourite)
            runCurrent()
            assertEquals(listOf<ThreadEvent>(ThreadEvent.ShowError(SessionError.NotFound)), events)
            assertEquals(false, viewModel.shownPost("2").isFavourited)
        }

    @Test
    fun `reports a toggle without a session as unauthorized`() =
        runTest(dispatcher) {
            val viewModel = newViewModel(sessions = SessionProvider { null })
            val events = collectEvents(viewModel)
            viewModel.onPostAction(focus, PostAction.ToggleBoost)
            runCurrent()
            assertEquals(listOf<ThreadEvent>(ThreadEvent.ShowError(SessionError.Unauthorized)), events)
        }

    @Test
    fun `replaces the poll after a vote`() =
        runTest(dispatcher) {
            val voted = checkNotNull(reply.poll).copy(hasVoted = true, ownVotes = listOf(1), votesCount = 4)
            session.publishing.vote = { _, _ -> Outcome.Success(voted) }
            val viewModel = newViewModel()
            runCurrent()
            viewModel.onPostAction(reply, PostAction.Vote(choices = listOf(1)))
            runCurrent()
            assertEquals(listOf(ancestor.poll, focus.poll, voted), viewModel.shownPosts().map { it.poll })
            assertEquals(listOf("vote poll-3 [1]"), session.publishing.calls)
        }

    @Test
    fun `reports a failed vote and keeps the poll`() =
        runTest(dispatcher) {
            session.publishing.vote = { _, _ -> Outcome.Failure(SessionError.RateLimited(retryAfterSeconds = 5L)) }
            val viewModel = newViewModel()
            val events = collectEvents(viewModel)
            viewModel.onPostAction(reply, PostAction.Vote(choices = listOf(0)))
            runCurrent()
            assertEquals(listOf<ThreadEvent>(ThreadEvent.ShowError(SessionError.RateLimited(5L))), events)
            assertEquals(reply.poll, viewModel.shownPost("3").poll)
        }

    @Test
    fun `reports a vote without a session as unauthorized`() =
        runTest(dispatcher) {
            val viewModel = newViewModel(sessions = SessionProvider { null })
            val events = collectEvents(viewModel)
            viewModel.onPostAction(reply, PostAction.Vote(choices = listOf(0)))
            runCurrent()
            assertEquals(listOf<ThreadEvent>(ThreadEvent.ShowError(SessionError.Unauthorized)), events)
        }

    @Test
    fun `ignores a vote on a post without a poll`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            val events = collectEvents(viewModel)
            viewModel.onPostAction(reply.copy(poll = null), PostAction.Vote(choices = listOf(0)))
            runCurrent()
            assertEquals(emptyList(), events)
            assertEquals(emptyList(), session.publishing.calls)
        }

    @Test
    fun `turns navigation actions into events`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            val events = collectEvents(viewModel)
            viewModel.onPostAction(ancestor, PostAction.OpenThread)
            viewModel.onPostAction(focus, PostAction.OpenAuthor(focus.author))
            viewModel.onPostAction(reply, PostAction.Reply)
            viewModel.onPostAction(reply, PostAction.Quote)
            viewModel.onPostAction(reply, PostAction.OpenMedia(index = 1))
            runCurrent()
            assertEquals(
                listOf(
                    ThreadEvent.OpenThread("1"),
                    ThreadEvent.OpenProfile(focus.author.id),
                    ThreadEvent.Reply("3"),
                    ThreadEvent.Quote("3"),
                    ThreadEvent.OpenMedia("3", 1),
                ),
                events,
            )
        }

    @Test
    fun `turns a request for who engaged into an event`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            val events = collectEvents(viewModel)
            viewModel.onPostAction(reply, PostAction.OpenEngagement(EngagementKind.Boosts))
            runCurrent()
            assertEquals(listOf<ThreadEvent>(ThreadEvent.OpenEngagement("3", EngagementKind.Boosts)), events)
        }

    @Test
    fun `turns links into events`() =
        runTest(dispatcher) {
            session.search.resolveAccount = { Outcome.Success(focus.author.copy(id = "9")) }
            val viewModel = newViewModel()
            val events = collectEvents(viewModel)
            val tag = RichLink.Hashtag(name = "wired", url = "https://x/tags/wired")
            viewModel.onPostAction(focus, PostAction.OpenLink(tag))
            viewModel.onPostAction(focus, PostAction.OpenLink(RichLink.Url(url = "https://example.com/a")))
            val mention = RichLink.Mention(url = "https://x/@lain", text = "@lain")
            viewModel.onPostAction(focus, PostAction.OpenLink(mention))
            runCurrent()
            assertEquals(
                listOf(
                    ThreadEvent.OpenHashtag("wired"),
                    ThreadEvent.OpenUrl("https://example.com/a"),
                    ThreadEvent.OpenProfile("9"),
                ),
                events,
            )
            assertEquals(listOf("resolveAccount https://x/@lain"), session.search.calls)
        }

    /** The events that a tap on a mention of `@lain` gives. */
    private fun TestScope.tapMention(viewModel: ThreadViewModel): List<ThreadEvent> {
        val events = collectEvents(viewModel)
        val mention = RichLink.Mention(url = "https://x/@lain", text = "@lain")
        viewModel.onPostAction(focus, PostAction.OpenLink(mention))
        runCurrent()
        return events
    }

    @Test
    fun `a mention the server does not know opens its page`() =
        runTest(dispatcher) {
            session.search.resolveAccount = { Outcome.Failure(SessionError.NotFound) }
            val events = tapMention(newViewModel())
            assertEquals(listOf<ThreadEvent>(ThreadEvent.OpenUrl("https://x/@lain")), events)
        }

    @Test
    fun `a mention that fails to resolve shows the error`() =
        runTest(dispatcher) {
            session.search.resolveAccount = { Outcome.Failure(SessionError.Network("down")) }
            val events = tapMention(newViewModel())
            assertEquals(listOf<ThreadEvent>(ThreadEvent.ShowError(SessionError.Network("down"))), events)
        }

    @Test
    fun `a mention without a session shows signed out`() =
        runTest(dispatcher) {
            val events = tapMention(newViewModel(sessions = SessionProvider { null }))
            assertEquals(listOf<ThreadEvent>(ThreadEvent.ShowError(SessionError.Unauthorized)), events)
        }
}
