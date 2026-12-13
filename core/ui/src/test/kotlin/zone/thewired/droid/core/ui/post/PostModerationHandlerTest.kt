package zone.thewired.droid.core.ui.post

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.data.interactions.PostStore
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.model.Visibility
import zone.thewired.droid.core.protocol.session.AccountSession
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.testing.FailureDiagnostics
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Tests what a moderator's requests from the overflow menu do. */
@OptIn(ExperimentalCoroutinesApi::class)
class PostModerationHandlerTest {
    /** Reports the breadcrumbs of a failing test. */
    @get:Rule
    val diagnostics = FailureDiagnostics()

    /** The account the handler works for. */
    private val key = SampleData.accountKey()

    /** The account's session, whose admin calls the tests answer and read. */
    private val session = FakeAccountSession(key)

    /** The post moderated. */
    private val post = SampleData.post("1")

    /** What the handler handed to the screen. */
    private val sent = mutableListOf<PostNavigationEvent>()

    /** The messages logged so far. */
    private fun breadcrumbs(): List<String> = diagnostics.log.entries.map { it.message }

    /** A post store whose work runs in the test's background. */
    private fun TestScope.newStore(): PostStore =
        PostStore(sessions = SessionProvider { session }, scope = backgroundScope, log = diagnostics.log)

    /** Asks a handler to do [action] on the post and runs what that starts. */
    private fun TestScope.moderate(
        action: PostModeration,
        store: PostStore = newStore(),
        account: AccountKey? = key,
        open: suspend () -> AccountSession? = { session },
    ) {
        val handler =
            PostModerationHandler(
                account = account,
                store = store,
                session = open,
                scope = backgroundScope,
                log = diagnostics.log,
                send = { sent += it },
            )
        handler.handle(post = post, action = action)
        runCurrent()
    }

    /** The events a successful request shows: just [notice]. */
    private fun noticed(notice: PostNotice): List<PostNavigationEvent> = listOf(PostNavigationEvent.Notice(notice))

    /** The events a refused request shows: just [error]. */
    private fun shown(error: SessionError): List<PostNavigationEvent> = listOf(PostNavigationEvent.ShowError(error))

    @Test
    fun `marking sensitive stores the server's post and says so`() =
        runTest {
            val changed = post.copy(isSensitive = true)
            session.admin.posts.setSensitive = { _, _ -> Outcome.Success(changed) }
            val store = newStore()

            moderate(action = PostModeration.SetSensitive(isSensitive = true), store = store)

            assertEquals(noticed(PostNotice.Sensitized), sent)
            assertEquals(mapOf("1" to changed), store.overrides(key).value)
            assertEquals(listOf("setSensitive 1 true"), session.admin.posts.calls)
            assertTrue("moderation done: Sensitized" in breadcrumbs())
        }

    @Test
    fun `unmarking says so`() =
        runTest {
            session.admin.posts.setSensitive = { _, _ -> Outcome.Success(post.copy(isSensitive = false)) }

            moderate(PostModeration.SetSensitive(isSensitive = false))

            assertEquals(noticed(PostNotice.Unsensitized), sent)
            assertEquals(listOf("setSensitive 1 false"), session.admin.posts.calls)
        }

    @Test
    fun `narrowing stores the post and says so`() =
        runTest {
            val changed = post.copy(visibility = Visibility.Unlisted)
            session.admin.posts.setVisibility = { _, _ -> Outcome.Success(changed) }
            val store = newStore()

            moderate(action = PostModeration.SetVisibility(visibility = Visibility.Unlisted), store = store)

            assertEquals(noticed(PostNotice.VisibilityNarrowed), sent)
            assertEquals(mapOf("1" to changed), store.overrides(key).value)
            assertEquals(listOf("setVisibility 1 Unlisted"), session.admin.posts.calls)
        }

    @Test
    fun `deleting drops the post from every list`() =
        runTest {
            session.admin.posts.delete = { Outcome.Success(Unit) }
            val store = newStore()

            moderate(action = PostModeration.Delete, store = store)

            assertEquals(noticed(PostNotice.Deleted), sent)
            assertTrue("1" in store.deleted(key).value)
            assertEquals(listOf("delete 1"), session.admin.posts.calls)
        }

    @Test
    fun `a refused moderation shows the error`() =
        runTest {
            session.admin.posts.setSensitive = { _, _ -> Outcome.Failure(SessionError.Forbidden) }
            session.admin.posts.setVisibility = { _, _ -> Outcome.Failure(SessionError.Forbidden) }
            session.admin.posts.delete = { Outcome.Failure(SessionError.Forbidden) }
            val store = newStore()
            val actions =
                listOf(
                    PostModeration.SetSensitive(isSensitive = true),
                    PostModeration.SetVisibility(visibility = Visibility.FollowersOnly),
                    PostModeration.Delete,
                )

            actions.forEach { action ->
                sent.clear()
                moderate(action = action, store = store)
                assertEquals(shown(SessionError.Forbidden), sent, action.toString())
            }

            assertEquals(emptyMap<String, Post>(), store.overrides(key).value)
            assertEquals(emptySet<String>(), store.deleted(key).value)
            assertTrue("moderation failed: Forbidden" in breadcrumbs())
            assertTrue("moderator delete failed: Forbidden" in breadcrumbs())
        }

    @Test
    fun `without a session the reader counts as signed out`() =
        runTest {
            moderate(action = PostModeration.Delete, open = { null })

            assertEquals(shown(SessionError.Unauthorized), sent)
            assertTrue("moderation skipped: no session" in breadcrumbs())
        }

    @Test
    fun `without an account the reader counts as signed out`() =
        runTest {
            moderate(action = PostModeration.Delete, account = null)

            assertEquals(shown(SessionError.Unauthorized), sent)
            assertEquals(emptyList<String>(), session.admin.posts.calls)
        }
}
