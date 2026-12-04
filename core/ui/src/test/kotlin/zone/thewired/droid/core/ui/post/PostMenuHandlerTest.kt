package zone.thewired.droid.core.ui.post

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.data.interactions.PostStore
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.Relationship
import zone.thewired.droid.core.protocol.session.AccountSession
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.testing.FailureDiagnostics
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Tests what the overflow menu's requests do. */
@OptIn(ExperimentalCoroutinesApi::class)
class PostMenuHandlerTest {
    @get:Rule
    val diagnostics = FailureDiagnostics()

    private val key = SampleData.accountKey()
    private val session = FakeAccountSession(key)
    private val post = SampleData.post("1")
    private val sent = mutableListOf<PostNavigationEvent>()
    private val signedOut = listOf<PostNavigationEvent>(PostNavigationEvent.ShowError(SessionError.Unauthorized))
    private val relationship =
        Relationship(
            accountId = post.author.id,
            isFollowing = false,
            isFollowedBy = false,
            isRequested = false,
            isBlocking = false,
            isMuting = false,
        )

    private fun breadcrumbs(): List<String> = diagnostics.log.entries.map { it.message }

    private fun TestScope.newStore(): PostStore =
        PostStore(sessions = SessionProvider { session }, scope = backgroundScope, log = diagnostics.log)

    /** Asks a handler to delete the post, or to do [action], and runs what that starts. */
    private fun TestScope.delete(
        store: PostStore,
        account: AccountKey? = key,
        open: suspend () -> AccountSession? = { session },
        action: PostMenuAction = PostMenuAction.Delete,
    ) {
        val handler =
            PostMenuHandler(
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

    @Test
    fun `deletes on the server, drops the post and says so`() =
        runTest {
            session.publishing.delete = { Outcome.Success(Unit) }
            val store = newStore()
            delete(store)
            assertEquals(listOf("delete 1"), session.publishing.calls)
            assertTrue("1" in store.deleted(key).value)
            assertEquals(listOf<PostNavigationEvent>(PostNavigationEvent.Notice(PostNotice.Deleted)), sent)
        }

    @Test
    fun `reports a failed delete and keeps the post`() =
        runTest {
            session.publishing.delete = { Outcome.Failure(SessionError.NotFound) }
            val store = newStore()
            delete(store)
            assertEquals(listOf<PostNavigationEvent>(PostNavigationEvent.ShowError(SessionError.NotFound)), sent)
            assertEquals(emptySet<String>(), store.deleted(key).value)
            assertTrue("delete failed: NotFound" in diagnostics.log.entries.map { it.message })
        }

    @Test
    fun `a missing session shows as signed out`() =
        runTest {
            delete(store = newStore(), open = { null })
            assertEquals(signedOut, sent)
        }

    @Test
    fun `no account shows as signed out`() =
        runTest {
            delete(store = newStore(), account = null)
            assertEquals(signedOut, sent)
            assertEquals(emptyList<String>(), session.publishing.calls)
        }

    @Test
    fun `mutes the author and says so`() =
        runTest {
            session.profiles.setMuting = { _, _ -> Outcome.Success(relationship.copy(isMuting = true)) }
            delete(store = newStore(), action = PostMenuAction.MuteAuthor)
            assertEquals("setMuting ${post.author.id} true", session.profiles.calls.last())
            assertEquals<PostNavigationEvent>(PostNavigationEvent.Notice(PostNotice.AuthorMuted), sent.last())
            assertTrue("AuthorMuted done" in breadcrumbs())
        }

    @Test
    fun `blocks the author and says so`() =
        runTest {
            session.profiles.setBlocking = { _, _ -> Outcome.Success(relationship.copy(isBlocking = true)) }
            delete(store = newStore(), action = PostMenuAction.BlockAuthor)
            assertEquals("setBlocking ${post.author.id} true", session.profiles.calls.last())
            assertEquals<PostNavigationEvent>(PostNavigationEvent.Notice(PostNotice.AuthorBlocked), sent.last())
        }

    @Test
    fun `reports a failed mute`() =
        runTest {
            session.profiles.setMuting = { _, _ -> Outcome.Failure(SessionError.NotFound) }
            delete(store = newStore(), action = PostMenuAction.MuteAuthor)
            assertEquals(listOf<PostNavigationEvent>(PostNavigationEvent.ShowError(SessionError.NotFound)), sent)
            assertTrue("AuthorMuted failed: NotFound" in breadcrumbs())
        }

    @Test
    fun `reports a failed block`() =
        runTest {
            session.profiles.setBlocking = { _, _ -> Outcome.Failure(SessionError.NotFound) }
            delete(store = newStore(), action = PostMenuAction.BlockAuthor)
            assertEquals(listOf<PostNavigationEvent>(PostNavigationEvent.ShowError(SessionError.NotFound)), sent)
            assertTrue("AuthorBlocked failed: NotFound" in breadcrumbs())
        }

    @Test
    fun `muting without a session shows as signed out`() =
        runTest {
            delete(store = newStore(), open = { null }, action = PostMenuAction.MuteAuthor)
            assertEquals(signedOut, sent)
            assertEquals(emptyList<String>(), session.profiles.calls)
        }
}
