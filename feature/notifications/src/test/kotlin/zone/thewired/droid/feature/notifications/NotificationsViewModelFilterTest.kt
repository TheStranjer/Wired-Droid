package zone.thewired.droid.feature.notifications

import androidx.paging.testing.ErrorRecovery
import androidx.paging.testing.LoadErrorHandler
import androidx.paging.testing.asSnapshot
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Rule
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.data.interactions.PostStore
import zone.thewired.droid.core.data.notifications.UnreadNotifications
import zone.thewired.droid.core.data.refresh.RefreshSignals
import zone.thewired.droid.core.data.streaming.StreamHub
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.NotificationType
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.session.NotificationGroup
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.protocol.session.StreamEvent
import zone.thewired.droid.core.testing.FailureDiagnostics
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

/** The kind filter and the grouped rows of [NotificationsViewModel]. */
@OptIn(ExperimentalCoroutinesApi::class)
class NotificationsViewModelFilterTest {
    @get:Rule
    val diagnostics = FailureDiagnostics()

    private val dispatcher = StandardTestDispatcher()
    private val key = SampleData.accountKey()
    private val plain = FakeAccountSession(account = key)
    private val grouped =
        FakeAccountSession(account = key, capabilities = Capabilities(setOf(Capability.GroupedNotifications)))
    private val hubScope = CoroutineScope(SupervisorJob() + dispatcher)
    private val lines = mutableListOf<String>()
    private val follows =
        group(
            type = NotificationType.Follow,
            newestId = "9",
            count = 3,
            accounts = listOf("a", "b"),
        )
    private val mentions = group(type = NotificationType.Mention, newestId = "5", count = 1, accounts = listOf("c"))

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        listOf(plain, grouped).forEach { session ->
            session.streaming.events = { MutableSharedFlow<StreamEvent>() }
        }
        plain.notifications.notifications = { Outcome.Success(Page(emptyList(), null, null)) }
        answerGroups(follows, mentions)
    }

    @AfterTest
    fun tearDown() {
        hubScope.cancel()
        Dispatchers.resetMain()
    }

    private fun group(
        type: NotificationType,
        newestId: String,
        count: Int,
        accounts: List<String>,
    ): NotificationGroup =
        NotificationGroup(
            key = "group-$newestId",
            type = type,
            count = count,
            newestId = newestId,
            latestAt = Instant.fromEpochSeconds(1_700_000_000L),
            accounts = accounts.map { SampleData.author(it) },
            post = if (type == NotificationType.Mention) SampleData.post("1") else null,
            reaction = null,
        )

    private fun answerGroups(vararg groups: NotificationGroup) {
        grouped.notifications.groupedNotifications = { _, _ ->
            Outcome.Success(Page(groups.toList(), null, null))
        }
    }

    private fun newViewModel(session: FakeAccountSession): NotificationsViewModel {
        val log =
            LogSink { level, tag, message ->
                lines += message
                diagnostics.log.log(level, tag, message)
            }
        val sessions = SessionProvider { session }
        val hub = StreamHub(sessions = sessions, scope = hubScope)
        return NotificationsViewModel(
            account = key.storageKey,
            sessions = sessions,
            hub = hub,
            unread = UnreadNotifications(sessions = sessions, hub = hub, log = log),
            store = PostStore(sessions = sessions, scope = hubScope, log = log),
            signals = RefreshSignals(log),
            log = log,
        )
    }

    private fun markReadCalls(session: FakeAccountSession): List<String> =
        session.notifications.calls.filter { it.startsWith("markRead") }

    @Test
    fun `reads groups where the server groups notifications`() =
        runTest(dispatcher) {
            val shown = newViewModel(grouped).notifications.asSnapshot()
            assertEquals(listOf("group-9", "group-5"), shown.map { it.key })
            assertEquals(3, shown.first().count)
            assertEquals(1, shown.first().others.size)
            assertEquals(1, grouped.notifications.calls.count { it == "groupedNotifications null" })
            assertEquals(0, grouped.notifications.calls.count { it.startsWith("notifications ") })
        }

    @Test
    fun `the newest groups mark everything up to them read`() =
        runTest(dispatcher) {
            newViewModel(grouped).notifications.asSnapshot()
            assertEquals(listOf("markRead 9"), markReadCalls(grouped))
            assertEquals(1, lines.count { it == "marked read up to 9" })
        }

    @Test
    fun `a filter asks for its kinds and marks nothing read`() =
        runTest(dispatcher) {
            val viewModel = newViewModel(plain)
            viewModel.selectFilter(NotificationFilter.Follows)
            viewModel.notifications.asSnapshot()
            assertEquals(NotificationFilter.Follows, viewModel.state.value.filter)
            assertEquals(listOf("notifications null types=Follow,FollowRequest"), plain.notifications.calls)
            assertEquals(1, lines.count { it == "filter chosen: Follows" })
        }

    @Test
    fun `a new filter starts the list over`() =
        runTest(dispatcher) {
            val viewModel = newViewModel(plain)
            viewModel.notifications.asSnapshot()
            viewModel.selectFilter(NotificationFilter.Boosts)
            runCurrent()
            viewModel.notifications.asSnapshot()
            assertEquals(listOf("notifications null", "notifications null types=Boost"), plain.notifications.calls)
        }

    @Test
    fun `choosing the same filter again changes nothing`() =
        runTest(dispatcher) {
            val viewModel = newViewModel(plain)
            viewModel.notifications.asSnapshot()
            viewModel.selectFilter(NotificationFilter.All)
            runCurrent()
            assertEquals(1, lines.count { it.startsWith("page requested") })
            assertEquals(0, lines.count { it.startsWith("filter chosen") })
        }

    @Test
    fun `a grouped filter asks for its kinds`() =
        runTest(dispatcher) {
            val viewModel = newViewModel(grouped)
            viewModel.selectFilter(NotificationFilter.Mentions)
            viewModel.notifications.asSnapshot()
            assertEquals(listOf("groupedNotifications null types=Mention"), grouped.notifications.calls)
        }

    @Test
    fun `a failed group page marks nothing`() =
        runTest(dispatcher) {
            grouped.notifications.groupedNotifications = { _, _ -> Outcome.Failure(SessionError.NotFound) }
            val handler = LoadErrorHandler { ErrorRecovery.RETURN_CURRENT_SNAPSHOT }
            val shown = newViewModel(grouped).notifications.asSnapshot(handler)
            assertEquals(emptyList(), shown)
            assertEquals(emptyList(), markReadCalls(grouped))
            assertEquals(1, lines.count { it == "page failed: NotFound" })
        }

    @Test
    fun `an empty first group page marks nothing read`() =
        runTest(dispatcher) {
            answerGroups()
            assertEquals(emptyList(), newViewModel(grouped).notifications.asSnapshot())
            assertEquals(emptyList(), markReadCalls(grouped))
        }

    @Test
    fun `offers reactions where the server has them`() =
        runTest(dispatcher) {
            val reacting =
                FakeAccountSession(account = key, capabilities = Capabilities(setOf(Capability.EmojiReactions)))
            reacting.streaming.events = { MutableSharedFlow<StreamEvent>() }
            val offering = newViewModel(reacting)
            val lacking = newViewModel(plain)
            assertEquals(listOf(NotificationFilter.All), offering.state.value.filters)
            runCurrent()
            assertEquals(NotificationFilter.entries.toList(), offering.state.value.filters)
            assertEquals(NotificationFilter.entries - NotificationFilter.Reactions, lacking.state.value.filters)
        }
}
