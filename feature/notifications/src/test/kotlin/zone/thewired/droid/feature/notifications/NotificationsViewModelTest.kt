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
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Rule
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.data.interactions.PostChange
import zone.thewired.droid.core.data.interactions.PostStore
import zone.thewired.droid.core.data.notifications.NotificationEviction
import zone.thewired.droid.core.data.notifications.UnreadNotifications
import zone.thewired.droid.core.data.paging.SessionErrorException
import zone.thewired.droid.core.data.refresh.RefreshSignal
import zone.thewired.droid.core.data.refresh.RefreshSignals
import zone.thewired.droid.core.data.streaming.StreamHub
import zone.thewired.droid.core.logging.LogSink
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
import zone.thewired.droid.core.ui.post.PostNavigationEvent
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.time.Duration.Companion.minutes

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
        store: PostStore = PostStore(sessions = sessions, scope = hubScope, log = log),
        signals: RefreshSignals = RefreshSignals(log),
        eviction: NotificationEviction = NotificationEviction { _, _, _ -> },
    ): NotificationsViewModel {
        val hub = StreamHub(sessions = sessions, scope = hubScope)
        return NotificationsViewModel(
            account = account,
            sessions = sessions,
            hub = hub,
            unread = UnreadNotifications(sessions = sessions, hub = hub, log = log, eviction = eviction),
            store = store,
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

    /** The calls that marked notifications read, in order. */
    private fun markReadCalls(): List<String> = session.notifications.calls.filter { it.startsWith("markRead") }

    /** Collects the view model's events as a screen would; the list grows as events arrive. */
    private fun TestScope.collectEvents(viewModel: NotificationsViewModel): List<PostNavigationEvent> {
        val events = mutableListOf<PostNavigationEvent>()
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
            assertEquals(listOf(mention, follow, boost), viewModel.notifications.asSnapshot().map { it.notification })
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
            assertEquals(listOf(mention, follow, boost), shown.map { it.notification })
            assertEquals(
                listOf("notifications null", "markRead n1", "notifications older"),
                session.notifications.calls,
            )
        }

    @Test
    fun `loading the first page evicts what it shows as read`() =
        runTest(dispatcher) {
            val unseen = NotificationFixtures.notification(NotificationType.Follow, id = "3", post = null)
            val seen = NotificationFixtures.notification(NotificationType.Follow, id = "2", post = null)
            session.notifications.notifications = { page(unseen, seen.copy(isSeen = true)) }
            session.notifications.markRead = { Outcome.Success(Unit) }
            val evicted = mutableListOf<Pair<List<String>, String?>>()
            val eviction =
                NotificationEviction { _, items, lastReadId -> evicted += items.map { it.id } to lastReadId }
            newViewModel(eviction = eviction).notifications.asSnapshot()
            assertEquals(listOf<Pair<List<String>, String?>>(listOf("3", "2") to "3"), evicted)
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
            val refreshed = viewModel.notifications.asSnapshot { refresh() }
            assertEquals(listOf(newest, mention), refreshed.map { it.notification })
            assertEquals(listOf("markRead n1", "markRead n4"), markReadCalls())
        }

    @Test
    fun `shows the same notifications when marking them read fails`() =
        runTest(dispatcher) {
            session.notifications.markRead = { Outcome.Failure(SessionError.NotFound) }
            val lines = mutableListOf<String>()
            val viewModel = newViewModel(log = LogSink { _, _, message -> lines += message })
            val events = collectEvents(viewModel)
            assertEquals(listOf(mention, follow, boost), viewModel.notifications.asSnapshot().map { it.notification })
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
            // The page is loaded before the tap, as on screen: a page that arrives later replaces the change.
            viewModel.notifications.asSnapshot()
            viewModel.onPostAction(first, PostAction.ToggleFavourite)
            runCurrent()
            val shown = viewModel.notifications.asSnapshot()
            assertEquals(listOf(true, null, false), shown.map { it.notification.post?.isFavourited })
            val shownPost = shown.first().notification.post
            assertEquals(9, shownPost?.favouritesCount)
            assertEquals(listOf("setFavourite 1 true"), session.interactions.calls)
        }

    @Test
    fun `a fresh page replaces a settled change`() =
        runTest(dispatcher) {
            session.interactions.setFavourite = { _, favourite ->
                Outcome.Success(first.copy(isFavourited = favourite, favouritesCount = 9))
            }
            val store = PostStore(sessions = SessionProvider { session }, scope = hubScope, log = diagnostics.log)
            newViewModel(store = store).onPostAction(first, PostAction.ToggleFavourite)
            runCurrent()
            assertEquals(9, store.apply(key, first).favouritesCount)
            session.notifications.notifications = { page(mention.copy(post = first.copy(favouritesCount = 42))) }
            val reopened = newViewModel(store = store).notifications.asSnapshot()
            val reopenedPost = reopened.first().notification.post
            assertEquals(42, reopenedPost?.favouritesCount)
        }

    @Test
    fun `shows a change made on another screen`() =
        runTest(dispatcher) {
            session.interactions.setFavourite = { _, favourite ->
                Outcome.Success(first.copy(isFavourited = favourite))
            }
            val store = PostStore(sessions = SessionProvider { session }, scope = hubScope, log = diagnostics.log)
            val viewModel = newViewModel(store = store)
            viewModel.notifications.asSnapshot()
            val change = store.toggleFavourite(key, first)
            assertEquals(PostChange.Applied(first.copy(isFavourited = true)), change)
            assertEquals(
                true,
                viewModel.notifications
                    .asSnapshot()
                    .first()
                    .notification
                    .post
                    ?.isFavourited,
            )
        }

    @Test
    fun `reports a failed toggle and puts the post back`() =
        runTest(dispatcher) {
            session.interactions.setFavourite = { _, _ -> Outcome.Failure(SessionError.NotFound) }
            val viewModel = newViewModel()
            val events = collectEvents(viewModel)
            viewModel.onPostAction(first, PostAction.ToggleFavourite)
            runCurrent()
            assertEquals(listOf<PostNavigationEvent>(PostNavigationEvent.ShowError(SessionError.NotFound)), events)
            assertEquals(
                false,
                viewModel.notifications
                    .asSnapshot()
                    .first()
                    .notification
                    .post
                    ?.isFavourited,
            )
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
                    PostNavigationEvent.OpenThread("1"),
                    PostNavigationEvent.OpenProfile(first.author.id),
                    PostNavigationEvent.Reply("2"),
                    PostNavigationEvent.Quote("2"),
                    PostNavigationEvent.OpenMedia("2", 1),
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
            assertEquals(listOf<PostNavigationEvent>(PostNavigationEvent.OpenProfile(follow.account.id)), events)
        }

    @Test
    fun `leaves breadcrumbs for a page and a failure`() =
        runTest(dispatcher) {
            val lines = mutableListOf<String>()
            val log = LogSink { _, _, message -> lines += message }
            newViewModel(log = log).notifications.asSnapshot()
            session.notifications.notifications = { Outcome.Failure(SessionError.NotFound) }
            assertIs<SessionErrorException>(loadError(newViewModel(log = log)))
            assertEquals(2, lines.count { it.startsWith("page requested (first, All)") })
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
            assertEquals(1, viewModel.newCount.value)
            viewModel.onRefreshStarted()
            assertEquals(0, viewModel.newCount.value)
        }

    @Test
    fun `does not listen for live updates without a valid account`() =
        runTest(dispatcher) {
            newViewModel(account = "garbage").run { runCurrent() }
            assertEquals(emptyList(), session.streaming.calls)
        }
}
