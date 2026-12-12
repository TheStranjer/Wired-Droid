package zone.thewired.droid.core.data.interactions

import kotlinx.coroutines.CompletableDeferred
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
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.data.StoredAccount
import zone.thewired.droid.core.data.TestDoubles.account
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.Boost
import zone.thewired.droid.core.model.ConnectedReason
import zone.thewired.droid.core.model.Poll
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.model.Reaction
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.protocol.session.StreamEvent
import zone.thewired.droid.core.testing.FailureDiagnostics
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class PostStoreTest {
    @get:Rule
    val diagnostics = FailureDiagnostics()

    private val key = SampleData.accountKey()
    private val session = FakeAccountSession(key)
    private val api = session.interactions
    private val post = SampleData.post()

    private fun TestScope.newStore(
        sessions: SessionProvider = SessionProvider { session },
        log: LogSink = diagnostics.log,
        accounts: Flow<List<StoredAccount>> = emptyFlow(),
        streamEvents: (AccountKey) -> Flow<StreamEvent> = { emptyFlow() },
    ) = PostStore(
        sessions = sessions,
        scope = backgroundScope,
        log = log,
        accounts = accounts,
        streamEvents = streamEvents,
    )

    private fun PostStore.current(): Post = overrides(key).value.getValue(post.id)

    private fun messages(): List<String> = diagnostics.log.entries.map { it.message }

    private fun votedPoll(): Poll = checkNotNull(post.poll).copy(hasVoted = true, ownVotes = listOf(1))

    @Test
    fun `flips a favourite at once and keeps the server answer`() =
        runTest {
            val gate = CompletableDeferred<Outcome<Post>>()
            api.setFavourite = { _, _ -> gate.await() }
            val store = newStore()
            var change: PostChange? = null
            launch { change = store.toggleFavourite(key, post) }
            runCurrent()
            assertEquals(true, store.current().isFavourited)
            assertEquals(post.favouritesCount + 1, store.current().favouritesCount)
            val answer = post.copy(isFavourited = true, favouritesCount = 10)
            gate.complete(Outcome.Success(answer))
            runCurrent()
            assertEquals(answer, store.current())
            assertEquals<PostChange?>(PostChange.Applied(answer), change)
            assertEquals(listOf("setFavourite 1 true"), api.calls)
        }

    @Test
    fun `unfavouriting lowers the count but never below zero`() =
        runTest {
            val gate = CompletableDeferred<Outcome<Post>>()
            api.setFavourite = { _, _ -> gate.await() }
            val store = newStore()
            val unfavourited = post.copy(isFavourited = true, favouritesCount = 0)
            launch { val _ = store.toggleFavourite(key, unfavourited) }
            runCurrent()
            assertEquals(false, store.current().isFavourited)
            assertEquals(0, store.current().favouritesCount)
            assertEquals(listOf("setFavourite 1 false"), api.calls)
            gate.complete(Outcome.Failure(SessionError.NotFound))
            runCurrent()
        }

    @Test
    fun `boosts and bookmarks with their own requests`() =
        runTest {
            val store = newStore()
            val boosted = CompletableDeferred<Outcome<Post>>()
            api.setBoost = { _, _ -> boosted.await() }
            launch { val _ = store.toggleBoost(key, post) }
            runCurrent()
            assertEquals(true, store.current().isBoosted)
            assertEquals(post.boostsCount + 1, store.current().boostsCount)
            boosted.complete(Outcome.Success(store.current()))
            runCurrent()
            val bookmarked = CompletableDeferred<Outcome<Post>>()
            api.setBookmark = { _, _ -> bookmarked.await() }
            launch { val _ = store.toggleBookmark(key, post) }
            runCurrent()
            assertEquals(true, store.current().isBookmarked)
            bookmarked.complete(Outcome.Success(store.current()))
            runCurrent()
            assertEquals(listOf("setBoost 1 true", "setBookmark 1 true"), api.calls)
        }

    @Test
    fun `adds a reaction and takes it back`() =
        runTest {
            val added = Reaction(emoji = "👍", url = null, count = 1, isMine = true)
            val reacted = post.copy(reactions = post.reactions + added)
            api.setReaction = { _, _, react -> Outcome.Success(if (react) reacted else post) }
            val store = newStore()
            val first = store.toggleReaction(account = key, post = post, emoji = "👍", url = null)
            assertEquals<PostChange>(PostChange.Applied(reacted), first)
            assertEquals(added, store.current().reactions.last())
            val second = store.toggleReaction(account = key, post = reacted, emoji = "👍", url = null)
            assertEquals<PostChange>(PostChange.Applied(post), second)
            assertEquals(post.reactions, store.current().reactions)
            assertEquals(listOf("setReaction 1 👍 true", "setReaction 1 👍 false"), api.calls)
        }

    @Test
    fun `keeps the row's boost wrapper`() =
        runTest {
            val boost = Boost(id = "b1", by = SampleData.author("2"), createdAt = Instant.fromEpochSeconds(1))
            val row = post.copy(boost = boost)
            api.setFavourite = { _, _ -> Outcome.Success(post.copy(isFavourited = true, boost = null)) }
            val store = newStore()
            val change = store.toggleFavourite(key, row)
            assertEquals<PostChange>(PostChange.Applied(row.copy(isFavourited = true)), change)
            assertEquals(true, store.apply(key, row).isFavourited)
            assertEquals(boost, store.apply(key, row).boost)
            assertEquals(boost, store.current().boost)
        }

    @Test
    fun `keeps the row's connected reasons`() =
        runTest {
            val row = post.copy(connectedReasons = listOf(ConnectedReason.Followed))
            api.setFavourite = { _, _ -> Outcome.Success(post.copy(isFavourited = true)) }
            val store = newStore()
            val _ = store.toggleFavourite(key, row)
            assertEquals(true, store.apply(key, row).isFavourited)
            assertEquals(listOf(ConnectedReason.Followed), store.apply(key, row).connectedReasons)
        }

    @Test
    fun `a replaced post shows in every list of the account`() =
        runTest {
            val boost = Boost(id = "b1", by = SampleData.author("2"), createdAt = Instant.fromEpochSeconds(1))
            val boostedRow = post.copy(boost = boost)
            val store = newStore()
            store.replace(key, post.copy(isPinned = true))
            assertEquals(true, store.overrides(key).value["1"]?.isPinned)
            assertEquals(boostedRow.boost, store.apply(key, boostedRow).boost)
            assertTrue("post replaced (1)" in messages())
            assertEquals(emptyMap(), store.overrides(key.copy(userId = "2")).value)
        }

    @Test
    fun `an edit from the stream replaces the post`() =
        runTest {
            val events = MutableSharedFlow<StreamEvent>()
            val store = newStore(streamEvents = { events })
            backgroundScope.launch { store.followDeletions(key) }
            runCurrent()
            events.emit(StreamEvent.PostEdited(post.copy(content = "<p>edited</p>")))
            runCurrent()
            assertEquals("<p>edited</p>", store.overrides(key).value[post.id]?.content)
            assertTrue("stream: post edited (1)" in messages())
        }

    @Test
    fun `an edit for another account changes nothing here`() =
        runTest {
            val other = key.copy(userId = "2")
            val streams = listOf(key, other).associateWith { MutableSharedFlow<StreamEvent>() }
            val store = newStore(streamEvents = { streams.getValue(it) })
            backgroundScope.launch { store.followDeletions(key) }
            backgroundScope.launch { store.followDeletions(other) }
            runCurrent()
            streams.getValue(other).emit(StreamEvent.PostEdited(post.copy(content = "<p>edited</p>")))
            runCurrent()
            assertEquals(emptyMap(), store.overrides(key).value)
            assertEquals("<p>edited</p>", store.overrides(other).value[post.id]?.content)
        }

    @Test
    fun `rolls back and reports the failure`() =
        runTest {
            api.setFavourite = { _, _ -> Outcome.Failure(SessionError.NotFound) }
            val store = newStore()
            val change = store.toggleFavourite(key, post)
            assertEquals<PostChange>(PostChange.Failed(SessionError.NotFound), change)
            assertEquals(post, store.current())
            assertTrue("changes failed (1): NotFound" in messages())
        }

    @Test
    fun `rolls back as unauthorized without a session`() =
        runTest {
            val store = newStore(sessions = { null })
            val change = store.toggleFavourite(key, post)
            assertEquals<PostChange>(PostChange.Failed(SessionError.Unauthorized), change)
            assertEquals(post, store.current())
            assertTrue("no session for the account" in messages())
        }

    @Test
    fun `finishes the request after the caller is cancelled`() =
        runTest {
            val gate = CompletableDeferred<Outcome<Post>>()
            api.setFavourite = { _, _ -> gate.await() }
            val store = newStore()
            val caller = launch { val _ = store.toggleFavourite(key, post) }
            runCurrent()
            caller.cancel()
            runCurrent()
            val answer = post.copy(isFavourited = true, favouritesCount = 10)
            gate.complete(Outcome.Success(answer))
            runCurrent()
            assertEquals(answer, store.current())
        }

    @Test
    fun `shares changes with every reader of the account and keeps accounts apart`() =
        runTest {
            val answer = post.copy(isFavourited = true)
            api.setFavourite = { _, _ -> Outcome.Success(answer) }
            val store = newStore()
            val other = key.copy(userId = "2")
            val seen = store.overrides(key)
            val _ = store.toggleFavourite(key, post)
            assertEquals(mapOf(post.id to answer), seen.value)
            assertEquals(emptyMap(), store.overrides(other).value)
            assertEquals(post, store.apply(other, post))
        }

    @Test
    fun `votes and keeps the answered poll`() =
        runTest {
            val poll = votedPoll()
            session.publishing.vote = { _, _ -> Outcome.Success(poll) }
            val store = newStore()
            val change = store.vote(key, post, listOf(1))
            assertEquals<PostChange>(PostChange.Applied(post.copy(poll = poll)), change)
            assertEquals(poll, store.apply(key, post).poll)
            assertEquals(listOf("vote poll-1 [1]"), session.publishing.calls)
        }

    @Test
    fun `reports a failed vote and keeps the poll`() =
        runTest {
            val error = SessionError.RateLimited(5L)
            session.publishing.vote = { _, _ -> Outcome.Failure(error) }
            val store = newStore()
            assertEquals<PostChange>(PostChange.Failed(error), store.vote(key, post, listOf(1)))
            assertEquals(post.poll, store.apply(key, post).poll)
            assertTrue(messages().any { it.startsWith("vote failed:") })
        }

    @Test
    fun `skips a vote on a post without a poll`() =
        runTest {
            val store = newStore()
            assertEquals<PostChange>(PostChange.Skipped, store.vote(key, post.copy(poll = null), listOf(0)))
            assertEquals(emptyList(), session.publishing.calls)
        }

    @Test
    fun `reports a vote without a session as unauthorized`() =
        runTest {
            val store = newStore(sessions = { null })
            val change = store.vote(key, post, listOf(0))
            assertEquals<PostChange>(PostChange.Failed(SessionError.Unauthorized), change)
            assertTrue("no session for the account" in messages())
        }

    @Test
    fun `forgets an account once it is removed`() =
        runTest {
            val first = account("1")
            val second = account("2")
            val sessions =
                listOf(first, second).associate { stored ->
                    val opened = FakeAccountSession(stored.key)
                    opened.interactions.setFavourite = { _, _ -> Outcome.Success(post.copy(isFavourited = true)) }
                    stored.key to opened
                }
            val accounts = MutableStateFlow(listOf(first, second))
            val store = newStore(sessions = { sessions[it] }, accounts = accounts)
            runCurrent()
            val _ = store.toggleFavourite(first.key, post)
            val _ = store.toggleFavourite(second.key, post)
            val seen = store.overrides(first.key)
            accounts.value = listOf(second)
            runCurrent()
            assertEquals(emptyMap(), seen.value)
            assertEquals(emptyMap(), store.overrides(first.key).value)
            assertEquals(setOf(post.id), store.overrides(second.key).value.keys)
            assertTrue(messages().any { it.startsWith("account removed, its changes forgotten") })
        }

    @Test
    fun `keeps changes when no account list is given`() =
        runTest {
            val answer = post.copy(isFavourited = true)
            api.setFavourite = { _, _ -> Outcome.Success(answer) }
            val store = PostStore(sessions = { session }, scope = backgroundScope, log = diagnostics.log)
            val _ = store.toggleFavourite(key, post)
            runCurrent()
            assertEquals(answer, store.current())
        }

    @Test
    fun `leaves breadcrumbs for a toggle`() =
        runTest {
            api.setFavourite = { _, _ -> Outcome.Success(post.copy(isFavourited = true)) }
            val lines = mutableListOf<String>()
            val store = newStore(log = { _, _, message -> lines += message })
            val _ = store.toggleFavourite(key, post)
            val expected =
                listOf("favourite requested (1)", "round sent (1): Favourite(isOn=true)", "changes confirmed (1)")
            assertEquals(expected, lines)
        }
}
