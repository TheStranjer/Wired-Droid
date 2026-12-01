package zone.thewired.droid.core.data.interactions

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import zone.thewired.droid.core.model.Boost
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.model.Reaction
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.testing.FailureDiagnostics
import zone.thewired.droid.core.testing.SampleData
import zone.thewired.droid.core.testing.session.FakeInteractionApi
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class PostInteractionsTest {
    @get:Rule
    val diagnostics = FailureDiagnostics()

    private val api = FakeInteractionApi()
    private val post = SampleData.post()

    private fun TestScope.newInteractions() = PostInteractions(api, this)

    private fun PostInteractions.current(): Post = overrides.value.getValue(post.id)

    @Test
    fun `flips the favourite at once and keeps the server answer`() =
        runTest {
            val gate = CompletableDeferred<Outcome<Post>>()
            api.setFavourite = { _, _ -> gate.await() }
            val subject = newInteractions()
            subject.toggleFavourite(post)
            assertEquals(true, subject.current().isFavourited)
            assertEquals(post.favouritesCount + 1, subject.current().favouritesCount)
            val answer = post.copy(isFavourited = true, favouritesCount = 10)
            gate.complete(Outcome.Success(answer))
            advanceUntilIdle()
            assertEquals(answer, subject.current())
            assertEquals(listOf("setFavourite 1 true"), api.calls)
        }

    @Test
    fun `unfavouriting calls the api with false and lowers the count`() =
        runTest {
            val gate = CompletableDeferred<Outcome<Post>>()
            api.setFavourite = { _, _ -> gate.await() }
            val subject = newInteractions()
            subject.toggleFavourite(post.copy(isFavourited = true))
            assertEquals(false, subject.current().isFavourited)
            assertEquals(post.favouritesCount - 1, subject.current().favouritesCount)
            gate.complete(Outcome.Failure(SessionError.NotFound))
            advanceUntilIdle()
            assertEquals(listOf("setFavourite 1 false"), api.calls)
        }

    @Test
    fun `flips the boost and calls the boost api`() =
        runTest {
            val gate = CompletableDeferred<Outcome<Post>>()
            api.setBoost = { _, _ -> gate.await() }
            val subject = newInteractions()
            subject.toggleBoost(post)
            assertEquals(true, subject.current().isBoosted)
            assertEquals(post.boostsCount + 1, subject.current().boostsCount)
            gate.complete(Outcome.Success(subject.current()))
            advanceUntilIdle()
            assertEquals(listOf("setBoost 1 true"), api.calls)
        }

    @Test
    fun `unboosting calls the boost api with false`() =
        runTest {
            api.setBoost = { _, _ -> Outcome.Success(post) }
            val subject = newInteractions()
            subject.toggleBoost(post.copy(isBoosted = true))
            advanceUntilIdle()
            assertEquals(listOf("setBoost 1 false"), api.calls)
        }

    @Test
    fun `flips the bookmark and calls the bookmark api`() =
        runTest {
            val gate = CompletableDeferred<Outcome<Post>>()
            api.setBookmark = { _, _ -> gate.await() }
            val subject = newInteractions()
            subject.toggleBookmark(post)
            assertEquals(true, subject.current().isBookmarked)
            gate.complete(Outcome.Success(post.copy(isBookmarked = true)))
            advanceUntilIdle()
            subject.toggleBookmark(post)
            advanceUntilIdle()
            assertEquals(listOf("setBookmark 1 true", "setBookmark 1 false"), api.calls)
        }

    @Test
    fun `rolls back and emits the error when the call fails`() =
        runTest {
            val gate = CompletableDeferred<Outcome<Post>>()
            api.setFavourite = { _, _ -> gate.await() }
            val subject = newInteractions()
            val received = mutableListOf<SessionError>()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                subject.errors.collect { error -> received += error }
            }
            subject.toggleFavourite(post)
            gate.complete(Outcome.Failure(SessionError.Unauthorized))
            advanceUntilIdle()
            assertEquals(post, subject.current())
            assertEquals(listOf<SessionError>(SessionError.Unauthorized), received)
        }

    @Test
    fun `rolls back to the earlier override and not to the list row`() =
        runTest {
            api.setBookmark = { _, _ -> Outcome.Success(post.copy(isBookmarked = true)) }
            api.setFavourite = { _, _ -> Outcome.Failure(SessionError.NotFound) }
            val subject = newInteractions()
            subject.toggleBookmark(post)
            advanceUntilIdle()
            subject.toggleFavourite(post)
            advanceUntilIdle()
            assertEquals(true, subject.current().isBookmarked)
            assertEquals(false, subject.current().isFavourited)
        }

    @Test
    fun `counts never go below zero`() =
        runTest {
            api.setFavourite = { _, _ -> Outcome.Failure(SessionError.NotFound) }
            api.setBoost = { _, _ -> Outcome.Failure(SessionError.NotFound) }
            val subject = newInteractions()
            subject.toggleFavourite(post.copy(isFavourited = true, favouritesCount = 0))
            assertEquals(0, subject.current().favouritesCount)
            advanceUntilIdle()
            val other = SampleData.post(id = "2")
            subject.toggleBoost(other.copy(isBoosted = true, boostsCount = 0))
            assertEquals(
                0,
                subject.overrides.value
                    .getValue("2")
                    .boostsCount,
            )
            advanceUntilIdle()
        }

    @Test
    fun `ignores a second toggle while a call is in flight`() =
        runTest {
            val gate = CompletableDeferred<Outcome<Post>>()
            api.setFavourite = { _, _ -> gate.await() }
            val subject = newInteractions()
            subject.toggleFavourite(post)
            subject.toggleFavourite(post)
            subject.toggleFavourite(post)
            gate.complete(Outcome.Success(post.copy(isFavourited = true)))
            advanceUntilIdle()
            assertEquals(1, api.calls.size)
            subject.toggleFavourite(post)
            advanceUntilIdle()
            assertEquals(2, api.calls.size)
        }

    @Test
    fun `reacting shows the flipped list at once and keeps the server answer`() =
        runTest {
            val gate = CompletableDeferred<Outcome<Post>>()
            api.setReaction = { _, _, _ -> gate.await() }
            val subject = newInteractions()
            subject.toggleReaction(post, emoji = "blob", url = "https://x.test/blob.png")
            val added = Reaction(emoji = "blob", url = "https://x.test/blob.png", count = 1, isMine = true)
            assertEquals(post.reactions + added, subject.current().reactions)
            val answer = post.copy(reactions = listOf(added))
            gate.complete(Outcome.Success(answer))
            advanceUntilIdle()
            assertEquals(answer, subject.current())
            assertEquals(listOf("setReaction 1 blob true"), api.calls)
        }

    @Test
    fun `taking a reaction back calls the api with false`() =
        runTest {
            api.setReaction = { _, _, _ -> Outcome.Success(post) }
            val subject = newInteractions()
            val mine = Reaction(emoji = "🔥", url = null, count = 1, isMine = true)
            subject.toggleReaction(post.copy(reactions = listOf(mine)), emoji = "🔥", url = null)
            assertEquals(emptyList(), subject.current().reactions)
            advanceUntilIdle()
            assertEquals(listOf("setReaction 1 🔥 false"), api.calls)
        }

    @Test
    fun `a failed reaction rolls back and emits the error`() =
        runTest {
            val gate = CompletableDeferred<Outcome<Post>>()
            api.setReaction = { _, _, _ -> gate.await() }
            val subject = newInteractions()
            val received = mutableListOf<SessionError>()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                subject.errors.collect { error -> received += error }
            }
            subject.toggleReaction(post, emoji = "🔥", url = null)
            assertEquals(
                2,
                subject
                    .current()
                    .reactions
                    .single()
                    .count,
            )
            gate.complete(Outcome.Failure(SessionError.NotFound))
            advanceUntilIdle()
            assertEquals(post, subject.current())
            assertEquals(listOf<SessionError>(SessionError.NotFound), received)
        }

    @Test
    fun `ignores a second reaction while a call is in flight`() =
        runTest {
            val gate = CompletableDeferred<Outcome<Post>>()
            api.setReaction = { _, _, _ -> gate.await() }
            val subject = newInteractions()
            subject.toggleReaction(post, emoji = "🔥", url = null)
            subject.toggleReaction(post, emoji = "🔥", url = null)
            gate.complete(Outcome.Success(post))
            advanceUntilIdle()
            assertEquals(1, api.calls.size)
        }

    @Test
    fun `apply returns the override but keeps the boost of the list row`() =
        runTest {
            val boost = Boost(id = "b1", by = SampleData.author("2"), createdAt = Instant.fromEpochSeconds(1))
            api.setFavourite = { _, _ -> Outcome.Success(post.copy(isFavourited = true, boost = null)) }
            val subject = newInteractions()
            val row = post.copy(boost = boost)
            assertSame(row, subject.apply(row))
            subject.toggleFavourite(row)
            advanceUntilIdle()
            val applied = subject.apply(row)
            assertEquals(true, applied.isFavourited)
            assertEquals(boost, applied.boost)
            assertEquals(boost, subject.current().boost)
        }
}
