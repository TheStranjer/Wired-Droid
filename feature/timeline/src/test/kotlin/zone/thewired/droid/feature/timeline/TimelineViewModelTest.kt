package zone.thewired.droid.feature.timeline

import androidx.paging.LoadState
import androidx.paging.testing.ErrorRecovery
import androidx.paging.testing.LoadErrorHandler
import androidx.paging.testing.asSnapshot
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
import zone.thewired.droid.core.data.paging.SessionErrorException
import zone.thewired.droid.core.data.streaming.StreamHub
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.EngagementKind
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.protocol.session.StreamEvent
import zone.thewired.droid.core.protocol.session.TimelineKind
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
class TimelineViewModelTest {
    @get:Rule
    val diagnostics = FailureDiagnostics()

    private val dispatcher = StandardTestDispatcher()
    private val key = SampleData.accountKey()
    private val session = FakeAccountSession(account = key)
    private val first = SampleData.post("1")
    private val second = SampleData.post("2")
    private val stream = MutableSharedFlow<StreamEvent>()
    private val hubScope = CoroutineScope(SupervisorJob() + dispatcher)

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        session.timelines.timeline = { _, _ -> page(first, second) }
        session.streaming.events = { stream }
    }

    @AfterTest
    fun tearDown() {
        hubScope.cancel()
        Dispatchers.resetMain()
    }

    private fun page(vararg posts: Post): Outcome<Page<Post>> = Outcome.Success(Page(posts.toList(), null, null))

    private fun newViewModel(
        kind: TimelineKind = TimelineKind.Home,
        sessions: SessionProvider = SessionProvider { session },
        account: String = key.storageKey,
        log: LogSink = diagnostics.log,
    ) = TimelineViewModel(
        account = account,
        initialKind = kind,
        sessions = sessions,
        hub = StreamHub(sessions = sessions, scope = hubScope),
        log = log,
    )

    /** Collects the view model's events as a screen would; the list grows as events arrive. */
    private fun TestScope.collectEvents(viewModel: TimelineViewModel): List<TimelineEvent> {
        val events = mutableListOf<TimelineEvent>()
        backgroundScope.launch { viewModel.events.collect { events += it } }
        runCurrent()
        return events
    }

    @Test
    fun `loads the first page of the home timeline`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            assertEquals(listOf(first, second), viewModel.posts.asSnapshot())
            assertEquals(listOf("timeline Home null"), session.timelines.calls)
            assertEquals(TimelineKind.Home, viewModel.kind.value)
        }

    @Test
    fun `reloads with the new kind when another one is selected`() =
        runTest(dispatcher) {
            session.timelines.timeline = { kind, _ -> if (kind == TimelineKind.Local) page(second) else page(first) }
            val viewModel = newViewModel()
            assertEquals(listOf(first), viewModel.posts.asSnapshot())
            viewModel.selectKind(TimelineKind.Local)
            runCurrent()
            assertEquals(TimelineKind.Local, viewModel.kind.value)
            assertEquals(listOf(second), viewModel.posts.asSnapshot())
            assertEquals(listOf("timeline Home null", "timeline Local null"), session.timelines.calls)
        }

    @Test
    fun `switches between home, local and federated only`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            viewModel.selectKind(TimelineKind.Federated)
            assertEquals(TimelineKind.Federated, viewModel.kind.value)
            viewModel.selectKind(TimelineKind.Bookmarks)
            viewModel.selectKind(TimelineKind.Hashtag("wired"))
            assertEquals(TimelineKind.Federated, viewModel.kind.value)
        }

    @Test
    fun `keeps a hashtag timeline fixed`() =
        runTest(dispatcher) {
            val viewModel = newViewModel(kind = TimelineKind.Hashtag("wired"))
            viewModel.selectKind(TimelineKind.Home)
            assertEquals(TimelineKind.Hashtag("wired"), viewModel.kind.value)
            assertEquals(listOf(first, second), viewModel.posts.asSnapshot())
            assertEquals(listOf("timeline Hashtag(name=wired) null"), session.timelines.calls)
        }

    /** The error the first load of [viewModel]'s posts ended with. */
    private suspend fun loadError(viewModel: TimelineViewModel): Throwable? {
        var failure: Throwable? = null
        val handler =
            LoadErrorHandler { combinedLoadStates ->
                failure = (combinedLoadStates.refresh as? LoadState.Error)?.error
                ErrorRecovery.RETURN_CURRENT_SNAPSHOT
            }
        viewModel.posts.asSnapshot(handler)
        return failure
    }

    @Test
    fun `fails the load as unauthorized when the account has no session`() =
        runTest(dispatcher) {
            val failure = loadError(newViewModel(sessions = SessionProvider { null }))
            assertEquals(SessionError.Unauthorized, assertIs<SessionErrorException>(failure).error)
            assertEquals(emptyList(), session.timelines.calls)
        }

    @Test
    fun `leaves breadcrumbs for a page and a failure`() =
        runTest(dispatcher) {
            val lines = mutableListOf<String>()
            session.timelines.timeline = { kind, _ ->
                if (kind == TimelineKind.Local) Outcome.Failure(SessionError.NotFound) else page(first, second)
            }
            val viewModel = newViewModel(log = LogSink { _, _, message -> lines += message })
            viewModel.posts.asSnapshot()
            viewModel.selectKind(TimelineKind.Local)
            runCurrent()
            assertIs<SessionErrorException>(loadError(viewModel))
            assertEquals(true, lines.any { it.startsWith("page requested (") })
            assertEquals(true, lines.any { it.startsWith("page arrived: 2 posts, next cursor absent") })
            assertEquals(true, lines.any { it.startsWith("page failed:") })
            assertEquals(true, lines.any { it.startsWith("timeline switched to ") })
        }

    @Test
    fun `leaves a breadcrumb when the account has no session`() =
        runTest(dispatcher) {
            val lines = mutableListOf<String>()
            val viewModel =
                newViewModel(
                    sessions = SessionProvider { null },
                    log =
                        LogSink { _, _, message ->
                            lines +=
                                message
                        },
                )
            assertIs<SessionErrorException>(loadError(viewModel))
            assertEquals(true, lines.contains("no session for the account"))
        }

    @Test
    fun `leaves a breadcrumb when a vote fails`() =
        runTest(dispatcher) {
            val lines = mutableListOf<String>()
            session.publishing.vote = { _, _ -> Outcome.Failure(SessionError.NotFound) }
            val viewModel = newViewModel(log = LogSink { _, _, message -> lines += message })
            viewModel.onPostAction(first, PostAction.Vote(choices = listOf(0)))
            runCurrent()
            assertEquals(true, lines.any { it.startsWith("vote failed:") })
        }

    @Test
    fun `fails the load as unauthorized when the account key is malformed`() =
        runTest(dispatcher) {
            val failure = loadError(newViewModel(account = "garbage"))
            assertEquals(SessionError.Unauthorized, assertIs<SessionErrorException>(failure).error)
        }

    @Test
    fun `shows a favourite at once through the overrides`() =
        runTest(dispatcher) {
            session.interactions.setFavourite = { _, favourite ->
                Outcome.Success(first.copy(isFavourited = favourite, favouritesCount = 9))
            }
            val viewModel = newViewModel()
            runCurrent()
            viewModel.onPostAction(first, PostAction.ToggleFavourite)
            runCurrent()
            val shown = viewModel.posts.asSnapshot()
            assertEquals(listOf(true, false), shown.map { it.isFavourited })
            assertEquals(9, shown.first().favouritesCount)
            assertEquals(listOf("setFavourite 1 true"), session.interactions.calls)
        }

    @Test
    fun `boosts and bookmarks through the interactions`() =
        runTest(dispatcher) {
            session.interactions.setBoost = { _, boost -> Outcome.Success(first.copy(isBoosted = boost)) }
            session.interactions.setBookmark = { _, bookmark -> Outcome.Success(first.copy(isBookmarked = bookmark)) }
            val viewModel = newViewModel()
            runCurrent()
            viewModel.onPostAction(first, PostAction.ToggleBoost)
            viewModel.onPostAction(second, PostAction.ToggleBookmark)
            runCurrent()
            assertEquals(listOf("setBoost 1 true", "setBookmark 2 true"), session.interactions.calls)
        }

    @Test
    fun `reacts to a post through the interactions`() =
        runTest(dispatcher) {
            session.interactions.setReaction = { _, _, _ -> Outcome.Success(first) }
            val viewModel = newViewModel()
            runCurrent()
            viewModel.onPostAction(first, PostAction.ToggleReaction("👍", null))
            runCurrent()
            assertEquals(listOf("setReaction 1 👍 true"), session.interactions.calls)
        }

    @Test
    fun `reports a failed toggle and puts the post back`() =
        runTest(dispatcher) {
            session.interactions.setFavourite = { _, _ -> Outcome.Failure(SessionError.NotFound) }
            val viewModel = newViewModel()
            val events = collectEvents(viewModel)
            viewModel.onPostAction(first, PostAction.ToggleFavourite)
            runCurrent()
            assertEquals(listOf<TimelineEvent>(TimelineEvent.ShowError(SessionError.NotFound)), events)
            assertEquals(
                false,
                viewModel.posts
                    .asSnapshot()
                    .first()
                    .isFavourited,
            )
        }

    @Test
    fun `reports a toggle without a session as unauthorized`() =
        runTest(dispatcher) {
            val viewModel = newViewModel(sessions = SessionProvider { null })
            val events = collectEvents(viewModel)
            viewModel.onPostAction(first, PostAction.ToggleBoost)
            runCurrent()
            assertEquals(listOf<TimelineEvent>(TimelineEvent.ShowError(SessionError.Unauthorized)), events)
        }

    @Test
    fun `replaces the poll after a vote`() =
        runTest(dispatcher) {
            val voted = checkNotNull(first.poll).copy(hasVoted = true, ownVotes = listOf(1), votesCount = 4)
            session.publishing.vote = { _, _ -> Outcome.Success(voted) }
            val viewModel = newViewModel()
            viewModel.onPostAction(first, PostAction.Vote(choices = listOf(1)))
            runCurrent()
            assertEquals(listOf(voted, second.poll), viewModel.posts.asSnapshot().map { it.poll })
            assertEquals(listOf("vote poll-1 [1]"), session.publishing.calls)
        }

    @Test
    fun `reports a failed vote and keeps the poll`() =
        runTest(dispatcher) {
            session.publishing.vote = { _, _ -> Outcome.Failure(SessionError.RateLimited(retryAfterSeconds = 5L)) }
            val viewModel = newViewModel()
            val events = collectEvents(viewModel)
            viewModel.onPostAction(first, PostAction.Vote(choices = listOf(0)))
            runCurrent()
            assertEquals(listOf<TimelineEvent>(TimelineEvent.ShowError(SessionError.RateLimited(5L))), events)
            assertEquals(
                first.poll,
                viewModel.posts
                    .asSnapshot()
                    .first()
                    .poll,
            )
        }

    @Test
    fun `reports a vote without a session as unauthorized`() =
        runTest(dispatcher) {
            val viewModel = newViewModel(sessions = SessionProvider { null })
            val events = collectEvents(viewModel)
            viewModel.onPostAction(first, PostAction.Vote(choices = listOf(0)))
            runCurrent()
            assertEquals(listOf<TimelineEvent>(TimelineEvent.ShowError(SessionError.Unauthorized)), events)
        }

    @Test
    fun `ignores a vote on a post without a poll`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            val events = collectEvents(viewModel)
            viewModel.onPostAction(first.copy(poll = null), PostAction.Vote(choices = listOf(0)))
            runCurrent()
            assertEquals(emptyList(), events)
            assertEquals(emptyList(), session.publishing.calls)
        }

    @Test
    fun `turns navigation actions into events`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            val events = collectEvents(viewModel)
            viewModel.onPostAction(first, PostAction.OpenThread)
            viewModel.onPostAction(first, PostAction.OpenAuthor(first.author))
            viewModel.onPostAction(second, PostAction.Reply)
            viewModel.onPostAction(second, PostAction.Quote)
            viewModel.onPostAction(second, PostAction.OpenMedia(index = 1))
            runCurrent()
            assertEquals(
                listOf(
                    TimelineEvent.OpenThread("1"),
                    TimelineEvent.OpenProfile(first.author.id),
                    TimelineEvent.Reply("2"),
                    TimelineEvent.Quote("2"),
                    TimelineEvent.OpenMedia("2", 1),
                ),
                events,
            )
        }

    @Test
    fun `turns a request for who engaged into an event`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            val events = collectEvents(viewModel)
            viewModel.onPostAction(second, PostAction.OpenEngagement(EngagementKind.Boosts))
            runCurrent()
            assertEquals(
                listOf<TimelineEvent>(TimelineEvent.OpenEngagement("2", EngagementKind.Boosts)),
                events,
            )
        }

    @Test
    fun `turns links into events`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            val events = collectEvents(viewModel)
            val tag = RichLink.Hashtag(name = "wired", url = "https://x/tags/wired")
            viewModel.onPostAction(first, PostAction.OpenLink(tag))
            viewModel.onPostAction(first, PostAction.OpenLink(RichLink.Url(url = "https://example.com/a")))
            val mention = RichLink.Mention(url = "https://x/@lain", text = "@lain")
            viewModel.onPostAction(first, PostAction.OpenLink(mention))
            runCurrent()
            assertEquals(
                listOf(
                    TimelineEvent.OpenHashtag("wired"),
                    TimelineEvent.OpenUrl("https://example.com/a"),
                    TimelineEvent.OpenUrl("https://x/@lain"),
                ),
                events,
            )
        }

    @Test
    fun `counts the new posts of the home timeline`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            runCurrent()
            assertEquals(0, viewModel.newCount.value)
            stream.emit(StreamEvent.NewPost(TimelineKind.Home, first))
            stream.emit(StreamEvent.NewPost(TimelineKind.Local, first))
            stream.emit(StreamEvent.NewPost(TimelineKind.Home, second))
            runCurrent()
            assertEquals(2, viewModel.newCount.value)
        }

    @Test
    fun `resets the count and asks for a refresh when the new posts are shown`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            val refreshes = mutableListOf<Unit>()
            backgroundScope.launch { viewModel.refreshRequests.collect { refreshes += it } }
            runCurrent()
            stream.emit(StreamEvent.NewPost(TimelineKind.Home, first))
            runCurrent()
            viewModel.showNew()
            runCurrent()
            assertEquals(0, viewModel.newCount.value)
            assertEquals(1, refreshes.size)
        }

    @Test
    fun `hides a deleted post`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            runCurrent()
            assertEquals(listOf(first, second), viewModel.posts.asSnapshot())
            stream.emit(StreamEvent.PostDeleted("1"))
            runCurrent()
            assertEquals(listOf(second), viewModel.posts.asSnapshot())
        }

    @Test
    fun `listens for live updates only while the home timeline is shown`() =
        runTest(dispatcher) {
            val viewModel = newViewModel(kind = TimelineKind.Local)
            runCurrent()
            assertEquals(emptyList(), session.streaming.calls)
            viewModel.selectKind(TimelineKind.Home)
            runCurrent()
            assertEquals(1, stream.subscriptionCount.value)
            viewModel.selectKind(TimelineKind.Federated)
            runCurrent()
            assertEquals(1, session.streaming.calls.size)
        }

    @Test
    fun `forgets the count when another timeline is selected but not when the same one is`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            runCurrent()
            stream.emit(StreamEvent.NewPost(TimelineKind.Home, first))
            runCurrent()
            viewModel.selectKind(TimelineKind.Home)
            assertEquals(1, viewModel.newCount.value)
            viewModel.selectKind(TimelineKind.Local)
            assertEquals(0, viewModel.newCount.value)
        }

    @Test
    fun `does not listen for live updates without a valid account`() =
        runTest(dispatcher) {
            newViewModel(account = "garbage").run { runCurrent() }
            assertEquals(emptyList(), session.streaming.calls)
        }
}
