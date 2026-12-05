package zone.thewired.droid.feature.profile

import androidx.paging.testing.asSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Rule
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.data.interactions.PostStore
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.protocol.session.AccountPostsFilter
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.testing.FailureDiagnostics
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class ProfileViewModelFilterTest {
    @get:Rule
    val diagnostics = FailureDiagnostics()

    private val dispatcher = StandardTestDispatcher()
    private val key = SampleData.accountKey()
    private val session = FakeAccountSession(account = key)
    private val first = SampleData.post("1")
    private val second = SampleData.post("2")
    private val lines = mutableListOf<String>()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        session.profiles.profile = { Outcome.Success(ProfileFixtures.profile()) }
        session.profiles.relationship = { Outcome.Success(ProfileFixtures.relationship(accountId = it)) }
        session.profiles.filteredPosts = { _, _, filter ->
            if (filter == AccountPostsFilter.Media) page(second) else page(first)
        }
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun page(post: Post): Outcome<Page<Post>> = Outcome.Success(Page(listOf(post), null, null))

    private fun TestScope.newViewModel(): ProfileViewModel {
        val log =
            LogSink { level, tag, message ->
                lines += message
                diagnostics.log.log(level, tag, message)
            }
        val sessions = SessionProvider { session }
        return ProfileViewModel(
            account = key.storageKey,
            accountId = "7",
            sessions = sessions,
            store = PostStore(sessions = sessions, scope = backgroundScope, log = log),
            log = log,
        )
    }

    /** The calls that asked for posts. */
    private fun postCalls(): List<String> = session.profiles.calls.filter { it.startsWith("posts ") }

    @Test
    fun `starts on posts without replies`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            assertEquals(AccountPostsFilter.Posts, viewModel.filter.value)
            assertEquals(listOf(first), viewModel.posts.asSnapshot())
            assertEquals("posts 7 null Posts", postCalls().first())
        }

    @Test
    fun `picking a filter reloads the posts with it`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            assertEquals(listOf(first), viewModel.posts.asSnapshot())
            viewModel.selectFilter(AccountPostsFilter.Media)
            runCurrent()
            assertEquals(AccountPostsFilter.Media, viewModel.filter.value)
            assertEquals(listOf(second), viewModel.posts.asSnapshot())
            assertTrue("posts 7 null Media" in postCalls())
            assertTrue("filter picked (media)" in lines)
            assertTrue("page requested (media, first)" in lines)
        }

    @Test
    fun `picking the shown filter does nothing`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            viewModel.posts.asSnapshot()
            val calls = postCalls()
            viewModel.selectFilter(AccountPostsFilter.Posts)
            runCurrent()
            assertEquals(calls, postCalls())
            assertFalse(lines.any { it.startsWith("filter picked") })
        }

    @Test
    fun `replies are asked without a filter`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            viewModel.selectFilter(AccountPostsFilter.WithReplies)
            viewModel.posts.asSnapshot()
            assertEquals("posts 7 null", postCalls().first())
        }
}
