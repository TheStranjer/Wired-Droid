package zone.thewired.droid.core.ui.post

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.data.interactions.PostStore
import zone.thewired.droid.core.model.AccountKey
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

    private fun TestScope.newStore(): PostStore =
        PostStore(sessions = SessionProvider { session }, scope = backgroundScope, log = diagnostics.log)

    /** Asks a handler to delete the post and runs what that starts. */
    private fun TestScope.delete(
        store: PostStore,
        account: AccountKey? = key,
        open: suspend () -> AccountSession? = { session },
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
        handler.handle(post = post, action = PostMenuAction.Delete)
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
}
