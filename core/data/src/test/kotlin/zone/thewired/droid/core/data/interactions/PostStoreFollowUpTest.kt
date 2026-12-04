package zone.thewired.droid.core.data.interactions

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.testing.FailureDiagnostics
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class PostStoreFollowUpTest {
    @get:Rule
    val diagnostics = FailureDiagnostics()

    private val key = SampleData.accountKey()
    private val session = FakeAccountSession(key)
    private val api = session.interactions
    private val post = SampleData.post()
    private val favourited = post.copy(isFavourited = true, favouritesCount = 10)

    /** One gate per held call, in the order the calls were made. */
    private val gates = mutableListOf<CompletableDeferred<Outcome<Post>>>()

    private suspend fun held(): Outcome<Post> = CompletableDeferred<Outcome<Post>>().also { gates += it }.await()

    private fun TestScope.newStore() = PostStore(sessions = { session }, scope = backgroundScope, log = diagnostics.log)

    private fun PostStore.current(): Post = overrides(key).value.getValue(post.id)

    private fun messages(): List<String> = diagnostics.log.entries.map { it.message }

    private fun TestScope.answer(
        call: Int,
        outcome: Outcome<Post>,
    ) {
        gates[call].complete(outcome)
        runCurrent()
    }

    @Test
    fun `a tap while a request is on its way sends one follow-up`() =
        runTest {
            api.setFavourite = { _, _ -> held() }
            val store = newStore()
            var first: PostChange? = null
            launch { first = store.toggleFavourite(key, post) }
            runCurrent()
            assertEquals<PostChange>(PostChange.Skipped, store.toggleFavourite(key, post))
            assertEquals(false, store.current().isFavourited)
            answer(call = 0, outcome = Outcome.Success(favourited))
            assertEquals(listOf("setFavourite 1 true", "setFavourite 1 false"), api.calls)
            assertEquals(false, store.current().isFavourited)
            val unfavourited = post.copy(favouritesCount = 9)
            answer(call = 1, outcome = Outcome.Success(unfavourited))
            assertEquals(unfavourited, store.current())
            assertEquals<PostChange?>(PostChange.Applied(unfavourited), first)
        }

    @Test
    fun `taps that cancel out send nothing more`() =
        runTest {
            api.setFavourite = { _, _ -> held() }
            val store = newStore()
            launch { val _ = store.toggleFavourite(key, post) }
            runCurrent()
            val _ = store.toggleFavourite(key, post)
            val _ = store.toggleFavourite(key, post)
            answer(call = 0, outcome = Outcome.Success(favourited))
            assertEquals(listOf("setFavourite 1 true"), api.calls)
            assertEquals(true, store.current().isFavourited)
        }

    @Test
    fun `a different change made meanwhile goes out in the follow-up round`() =
        runTest {
            api.setFavourite = { _, _ -> held() }
            api.setBoost = { _, _ -> Outcome.Success(favourited.copy(isBoosted = true)) }
            val store = newStore()
            launch { val _ = store.toggleFavourite(key, post) }
            runCurrent()
            val _ = store.toggleBoost(key, post)
            answer(call = 0, outcome = Outcome.Success(favourited))
            assertEquals(listOf("setFavourite 1 true", "setBoost 1 true"), api.calls)
            assertEquals(favourited.copy(isBoosted = true), store.current())
        }

    @Test
    fun `a failed follow-up puts back what the server confirmed`() =
        runTest {
            api.setFavourite = { _, _ -> held() }
            val store = newStore()
            var first: PostChange? = null
            launch { first = store.toggleFavourite(key, post) }
            runCurrent()
            val _ = store.toggleFavourite(key, post)
            answer(call = 0, outcome = Outcome.Success(favourited))
            answer(call = 1, outcome = Outcome.Failure(SessionError.NotFound))
            assertEquals(favourited, store.current())
            assertEquals<PostChange?>(PostChange.Failed(SessionError.NotFound), first)
        }

    @Test
    fun `a failed first request drops the queued taps`() =
        runTest {
            api.setFavourite = { _, _ -> held() }
            val store = newStore()
            launch { val _ = store.toggleFavourite(key, post) }
            runCurrent()
            val _ = store.toggleBoost(key, post)
            answer(call = 0, outcome = Outcome.Failure(SessionError.NotFound))
            assertEquals(listOf("setFavourite 1 true"), api.calls)
            assertEquals(post, store.current())
        }

    @Test
    fun `taps made during a round go out together in the next`() =
        runTest {
            val settled = favourited.copy(isBoosted = true, isBookmarked = true)
            api.setFavourite = { _, _ -> held() }
            api.setBoost = { _, _ -> Outcome.Success(favourited.copy(isBoosted = true)) }
            api.setBookmark = { _, _ -> Outcome.Success(settled) }
            val store = newStore()
            launch { val _ = store.toggleFavourite(key, post) }
            runCurrent()
            val _ = store.toggleBoost(key, post)
            val _ = store.toggleBookmark(key, post)
            answer(call = 0, outcome = Outcome.Success(favourited))
            assertEquals(listOf("setFavourite 1 true", "setBoost 1 true", "setBookmark 1 true"), api.calls)
            assertEquals(settled, store.current())
        }

    @Test
    fun `a failure within a round stops the rest of it`() =
        runTest {
            api.setFavourite = { _, _ -> held() }
            api.setBoost = { _, _ -> Outcome.Failure(SessionError.NotFound) }
            val store = newStore()
            launch { val _ = store.toggleFavourite(key, post) }
            runCurrent()
            val _ = store.toggleBoost(key, post)
            val _ = store.toggleBookmark(key, post)
            answer(call = 0, outcome = Outcome.Success(favourited))
            assertEquals(listOf("setFavourite 1 true", "setBoost 1 true"), api.calls)
            assertEquals(favourited, store.current())
        }

    @Test
    fun `a server that ignores the change gets no second round`() =
        runTest {
            api.setFavourite = { _, _ -> Outcome.Success(post) }
            val store = newStore()
            val _ = store.toggleFavourite(key, post)
            runCurrent()
            assertEquals(listOf("setFavourite 1 true"), api.calls)
            assertEquals(post, store.current())
        }

    @Test
    fun `a fresh copy replaces a settled change`() =
        runTest {
            api.setFavourite = { _, _ -> Outcome.Success(favourited) }
            val store = newStore()
            val _ = store.toggleFavourite(key, post)
            val fresh = favourited.copy(favouritesCount = 42)
            store.reconcile(key, listOf(fresh))
            assertEquals(fresh, store.apply(key, post))
            assertTrue("fresh copies replaced 1 changes" in messages())
        }

    @Test
    fun `a fresh copy leaves a change on its way alone`() =
        runTest {
            api.setFavourite = { _, _ -> held() }
            val store = newStore()
            launch { val _ = store.toggleFavourite(key, post) }
            runCurrent()
            store.reconcile(key, listOf(post))
            assertEquals(true, store.current().isFavourited)
            answer(call = 0, outcome = Outcome.Success(favourited))
            assertEquals(favourited, store.current())
        }

    @Test
    fun `a fresh copy of an unchanged post stores nothing`() =
        runTest {
            val store = newStore()
            store.reconcile(key, listOf(post))
            assertEquals(emptyMap(), store.overrides(key).value)
        }
}
