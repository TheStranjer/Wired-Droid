package zone.thewired.droid.feature.notifications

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
import zone.thewired.droid.core.data.notifications.UnreadNotifications
import zone.thewired.droid.core.data.paging.SessionErrorException
import zone.thewired.droid.core.data.streaming.StreamHub
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.EngagementKind
import zone.thewired.droid.core.model.Notification
import zone.thewired.droid.core.model.NotificationType
import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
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
import kotlin.test.assertIs

@OptIn(ExperimentalCoroutinesApi::class)
class NotificationsViewModelTest {
    @get:Rule
    val diagnostics = FailureDiagnostics()

    private val dispatcher = StandardTestDispatcher()
    private val key = SampleData.accountKey()
    private val session = FakeAccountSession(account = key)
    private val first = SampleData.post("1")
    private val second = SampleData.post("2")
    private val stream = MutableSharedFlow<StreamEvent>()
    private val hubScope = CoroutineScope(SupervisorJob() + dispatcher)
    private val mention = NotificationFixtures.notification(NotificationType.Mention, id = "n1", post = first)
    private val follow = NotificationFixtures.notification(NotificationType.Follow, id = "n2", post = null)
    private val boost = NotificationFixtures.notification(NotificationType.Boost, id = "n3", post = second)

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        session.notifications.notifications = { page(mention, follow, boost) }
        session.streaming.events = { stream }
    }

    @AfterTest
    fun tearDown() {
        hubScope.cancel()
        Dispatchers.resetMain()
    }

    private fun page(vararg notifications: Notification): Outcome<Page<Notification>> =
        Outcome.Success(Page(notifications.toList(), null, null))

    private fun newViewModel(
        sessions: SessionProvider = SessionProvider { session },
        account: String = key.storageKey,
        log: LogSink = diagnostics.log,
    ): NotificationsViewModel {
        val hub = StreamHub(sessions = sessions, scope = hubScope)
        return NotificationsViewModel(
            account = account,
            sessions = sessions,
            hub = hub,
            unread = UnreadNotifications(sessions = sessions, hub = hub, log = log),
            log = log,
        )
    }

    /** The calls that marked notifications read, in order. */
    private fun markReadCalls(): List<String> = session.notifications.calls.filter { it.startsWith("markRead") }

    /** Collects the view model's events as a screen would; the list grows as events arrive. */
    private fun TestScope.collectEvents(viewModel: NotificationsViewModel): List<NotificationsEvent> {
        val events = mutableListOf<NotificationsEvent>()
        backgroundScope.launch { viewModel.events.collect { events += it } }
        runCurrent()
        return events
    }

    /** The error the first load of [viewModel]'s notifications ended with. */
    private suspend fun loadError(viewModel: NotificationsViewModel): Throwable? {
        var failure: Throwable? = null
        val handler =
            LoadErrorHandler { combinedLoadStates ->
                failure = (combinedLoadStates.refresh as? LoadState.Error)?.error
                ErrorRecovery.RETURN_CURRENT_SNAPSHOT
            }
        viewModel.notifications.asSnapshot(handler)
        return failure
    }

    @Test
    fun `loads the first page of notifications`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            assertEquals(listOf(mention, follow, boost), viewModel.notifications.asSnapshot())
            assertEquals(listOf("notifications null", "markRead n1"), session.notifications.calls)
        }

    @Test
    fun `does not mark read again when an older page loads`() =
        runTest(dispatcher) {
            session.notifications.notifications = { cursor ->
                if (cursor == null) {
                    Outcome.Success(Page(listOf(mention, follow), next = Cursor("older"), previous = null))
                } else {
                    page(boost)
                }
            }
            val shown = newViewModel().notifications.asSnapshot { scrollTo(index = 2) }
            assertEquals(listOf(mention, follow, boost), shown)
            assertEquals(
                listOf("notifications null", "markRead n1", "notifications older"),
                session.notifications.calls,
            )
        }

    @Test
    fun `marks nothing read when the first page is empty`() =
        runTest(dispatcher) {
            session.notifications.notifications = { page() }
            assertEquals(emptyList(), newViewModel().notifications.asSnapshot())
            assertEquals(emptyList(), markReadCalls())
        }

    @Test
    fun `marks nothing read when the first page fails`() =
        runTest(dispatcher) {
            session.notifications.notifications = { Outcome.Failure(SessionError.NotFound) }
            assertIs<SessionErrorException>(loadError(newViewModel()))
            assertEquals(emptyList(), markReadCalls())
        }

    @Test
    fun `marks the newer notifications read when they are shown`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            viewModel.notifications.asSnapshot()
            val newest = NotificationFixtures.notification(NotificationType.Follow, id = "n4", post = null)
            session.notifications.notifications = { page(newest, mention) }
            viewModel.showNew()
            assertEquals(listOf(newest, mention), viewModel.notifications.asSnapshot { refresh() })
            assertEquals(listOf("markRead n1", "markRead n4"), markReadCalls())
        }

    @Test
    fun `shows the same notifications when marking them read fails`() =
        runTest(dispatcher) {
            session.notifications.markRead = { Outcome.Failure(SessionError.NotFound) }
            val lines = mutableListOf<String>()
            val viewModel = newViewModel(log = LogSink { _, _, message -> lines += message })
            val events = collectEvents(viewModel)
            assertEquals(listOf(mention, follow, boost), viewModel.notifications.asSnapshot())
            assertEquals(emptyList(), events)
            assertEquals(listOf("markRead n1"), markReadCalls())
            assertEquals(1, lines.count { it == "marked read up to n1" })
        }

    @Test
    fun `fails the load as unauthorized when the account has no session`() =
        runTest(dispatcher) {
            val failure = loadError(newViewModel(sessions = SessionProvider { null }))
            assertEquals(SessionError.Unauthorized, assertIs<SessionErrorException>(failure).error)
            assertEquals(emptyList(), session.notifications.calls)
        }

    @Test
    fun `fails the load as unauthorized when the account key is malformed`() =
        runTest(dispatcher) {
            val failure = loadError(newViewModel(account = "garbage"))
            assertEquals(SessionError.Unauthorized, assertIs<SessionErrorException>(failure).error)
        }

    @Test
    fun `fails the load with the error the server answered`() =
        runTest(dispatcher) {
            session.notifications.notifications = { Outcome.Failure(SessionError.NotFound) }
            val failure = loadError(newViewModel())
            assertEquals(SessionError.NotFound, assertIs<SessionErrorException>(failure).error)
        }

    @Test
    fun `shows a favourite on an embedded post at once through the overrides`() =
        runTest(dispatcher) {
            session.interactions.setFavourite = { _, favourite ->
                Outcome.Success(first.copy(isFavourited = favourite, favouritesCount = 9))
            }
            val viewModel = newViewModel()
            runCurrent()
            viewModel.onPostAction(first, PostAction.ToggleFavourite)
            runCurrent()
            val shown = viewModel.notifications.asSnapshot()
            assertEquals(listOf(true, null, false), shown.map { it.post?.isFavourited })
            assertEquals(9, shown.first().post?.favouritesCount)
            assertEquals(listOf("setFavourite 1 true"), session.interactions.calls)
        }

    @Test
    fun `boosts and bookmarks through the interactions`() =
        runTest(dispatcher) {
            session.interactions.setBoost = { _, isBoosted -> Outcome.Success(first.copy(isBoosted = isBoosted)) }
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
            assertEquals(listOf<NotificationsEvent>(NotificationsEvent.ShowError(SessionError.NotFound)), events)
            assertEquals(
                false,
                viewModel.notifications
                    .asSnapshot()
                    .first()
                    .post
                    ?.isFavourited,
            )
        }

    @Test
    fun `reports a toggle without a session as unauthorized`() =
        runTest(dispatcher) {
            val viewModel = newViewModel(sessions = SessionProvider { null })
            val events = collectEvents(viewModel)
            viewModel.onPostAction(first, PostAction.ToggleBoost)
            runCurrent()
            assertEquals(listOf<NotificationsEvent>(NotificationsEvent.ShowError(SessionError.Unauthorized)), events)
        }

    @Test
    fun `replaces the poll after a vote`() =
        runTest(dispatcher) {
            val voted = checkNotNull(first.poll).copy(hasVoted = true, ownVotes = listOf(1), votesCount = 4)
            session.publishing.vote = { _, _ -> Outcome.Success(voted) }
            val viewModel = newViewModel()
            viewModel.onPostAction(first, PostAction.Vote(choices = listOf(1)))
            runCurrent()
            assertEquals(listOf(voted, null, second.poll), viewModel.notifications.asSnapshot().map { it.post?.poll })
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
            val error = NotificationsEvent.ShowError(SessionError.RateLimited(5L))
            assertEquals(listOf<NotificationsEvent>(error), events)
            assertEquals(
                first.poll,
                viewModel.notifications
                    .asSnapshot()
                    .first()
                    .post
                    ?.poll,
            )
        }

    @Test
    fun `reports a vote without a session as unauthorized`() =
        runTest(dispatcher) {
            val viewModel = newViewModel(sessions = SessionProvider { null })
            val events = collectEvents(viewModel)
            viewModel.onPostAction(first, PostAction.Vote(choices = listOf(0)))
            runCurrent()
            assertEquals(listOf<NotificationsEvent>(NotificationsEvent.ShowError(SessionError.Unauthorized)), events)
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
                    NotificationsEvent.OpenThread("1"),
                    NotificationsEvent.OpenProfile(first.author.id),
                    NotificationsEvent.Reply("2"),
                    NotificationsEvent.Quote("2"),
                    NotificationsEvent.OpenMedia("2", 1),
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
                listOf<NotificationsEvent>(NotificationsEvent.OpenEngagement("2", EngagementKind.Boosts)),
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
            val link = RichLink.Mention(url = "https://x/@lain", text = "@lain")
            viewModel.onPostAction(first, PostAction.OpenLink(link))
            runCurrent()
            assertEquals(
                listOf(
                    NotificationsEvent.OpenHashtag("wired"),
                    NotificationsEvent.OpenUrl("https://example.com/a"),
                    NotificationsEvent.OpenUrl("https://x/@lain"),
                ),
                events,
            )
        }

    @Test
    fun `opens the profile of the account of a notification`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            val events = collectEvents(viewModel)
            viewModel.onOpenAccount(follow.account)
            runCurrent()
            assertEquals(listOf<NotificationsEvent>(NotificationsEvent.OpenProfile(follow.account.id)), events)
        }

    @Test
    fun `leaves breadcrumbs for a page and a failure`() =
        runTest(dispatcher) {
            val lines = mutableListOf<String>()
            val log = LogSink { _, _, message -> lines += message }
            newViewModel(log = log).notifications.asSnapshot()
            session.notifications.notifications = { Outcome.Failure(SessionError.NotFound) }
            assertIs<SessionErrorException>(loadError(newViewModel(log = log)))
            assertEquals(2, lines.count { it.startsWith("page requested (first)") })
            assertEquals(1, lines.count { it.startsWith("page arrived: 3 notifications, next cursor absent") })
            assertEquals(1, lines.count { it.startsWith("page failed:") })
        }

    @Test
    fun `leaves breadcrumbs for a missing session and a failed vote`() =
        runTest(dispatcher) {
            val lines = mutableListOf<String>()
            val log = LogSink { _, _, message -> lines += message }
            assertIs<SessionErrorException>(loadError(newViewModel(sessions = SessionProvider { null }, log = log)))
            session.publishing.vote = { _, _ -> Outcome.Failure(SessionError.NotFound) }
            newViewModel(log = log).onPostAction(first, PostAction.Vote(choices = listOf(0)))
            runCurrent()
            assertEquals(1, lines.count { it.startsWith("no session for the account") })
            assertEquals(1, lines.count { it.startsWith("vote failed:") })
        }

    @Test
    fun `counts the notifications that arrive live`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            runCurrent()
            assertEquals(0, viewModel.newCount.value)
            stream.emit(StreamEvent.NewNotification(mention))
            stream.emit(StreamEvent.PostDeleted("1"))
            stream.emit(StreamEvent.NewNotification(boost))
            runCurrent()
            assertEquals(2, viewModel.newCount.value)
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
            assertEquals(0, viewModel.newCount.value)
            assertEquals(1, refreshes.size)
        }

    @Test
    fun `does not listen for live updates without a valid account`() =
        runTest(dispatcher) {
            newViewModel(account = "garbage").run { runCurrent() }
            assertEquals(emptyList(), session.streaming.calls)
        }
}
