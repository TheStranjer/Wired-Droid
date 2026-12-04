package zone.thewired.droid.core.data.interactions

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import zone.thewired.droid.core.data.StoredAccount
import zone.thewired.droid.core.data.TestDoubles.account
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.StreamEvent
import zone.thewired.droid.core.protocol.session.TimelineKind
import zone.thewired.droid.core.testing.FailureDiagnostics
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

/** Tests how the post store keeps deleted posts. */
@OptIn(ExperimentalCoroutinesApi::class)
class PostStoreDeletionTest {
    @get:Rule
    val diagnostics = FailureDiagnostics()

    private val key = SampleData.accountKey()
    private val session = FakeAccountSession(key)
    private val post = SampleData.post("1")

    private fun TestScope.newStore(
        accounts: Flow<List<StoredAccount>> = emptyFlow(),
        events: Flow<StreamEvent> = emptyFlow(),
    ) = PostStore(
        sessions = { session },
        scope = backgroundScope,
        log = diagnostics.log,
        accounts = accounts,
        streamEvents = { events },
    )

    private fun deletionLines(): List<String> =
        diagnostics.log.entries
            .map { it.message }
            .filter { it == "post deleted (1)" }

    @Test
    fun `marks a post deleted and drops its change`() =
        runTest {
            session.interactions.setFavourite = { _, _ -> Outcome.Success(post.copy(isFavourited = true)) }
            val store = newStore()
            val _ = store.toggleFavourite(key, post)
            store.markDeleted(key, "1")
            assertEquals(setOf("1"), store.deleted(key).value)
            assertFalse("1" in store.overrides(key).value)
            assertEquals(listOf("post deleted (1)"), deletionLines())
        }

    @Test
    fun `notes each deletion once`() =
        runTest {
            val store = newStore()
            store.markDeleted(key, "1")
            store.markDeleted(key, "1")
            assertEquals(listOf("post deleted (1)"), deletionLines())
        }

    @Test
    fun `follows the deletions of the live updates`() =
        runTest {
            val events = MutableSharedFlow<StreamEvent>()
            val store = newStore(events = events)
            backgroundScope.launch { store.followDeletions(key) }
            runCurrent()
            events.emit(StreamEvent.PostDeleted("7"))
            events.emit(StreamEvent.NewPost(timeline = TimelineKind.Home, post = post))
            runCurrent()
            assertEquals(setOf("7"), store.deleted(key).value)
        }

    @Test
    fun `keeps deletions apart per account`() =
        runTest {
            val store = newStore()
            store.markDeleted(key, "1")
            assertEquals(emptySet(), store.deleted(account("2").key).value)
        }

    @Test
    fun `forgets the deletions of a removed account`() =
        runTest {
            val stored = account("1")
            val accounts = MutableStateFlow(listOf(stored))
            val store = newStore(accounts = accounts)
            runCurrent()
            store.markDeleted(stored.key, "1")
            val seen = store.deleted(stored.key)
            accounts.value = emptyList()
            runCurrent()
            assertEquals(emptySet(), seen.value)
        }
}
