package zone.thewired.droid.core.ui.post

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.data.interactions.PostStore
import zone.thewired.droid.core.data.listens.ShownListens
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.Boost
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.model.Scrobble
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.testing.FailureDiagnostics
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Instant

/** Tests the latest listens a post list lays over its posts. */
@OptIn(ExperimentalCoroutinesApi::class)
class PostFeedListensTest {
    @get:Rule
    val diagnostics = FailureDiagnostics()

    private val key = SampleData.accountKey()
    private val session = FakeAccountSession(key)
    private val post = SampleData.post("1")
    private val listen = SampleData.scrobble(id = "s1")
    private val fake = FakeShownListens()

    /** [ShownListens] whose listens a test sets and whose requests it can read back. */
    private class FakeShownListens : ShownListens {
        val shown = MutableStateFlow<Map<String, Scrobble>>(emptyMap())
        val requests = mutableListOf<Pair<AccountKey, String>>()

        override fun shown(account: AccountKey): Flow<Map<String, Scrobble>> = shown

        override fun request(
            account: AccountKey,
            authorId: String,
        ) {
            requests += account to authorId
        }
    }

    private fun TestScope.newStore(listens: ShownListens? = fake): PostStore =
        PostStore(
            sessions = SessionProvider { session },
            scope = backgroundScope,
            log = diagnostics.log,
            listens = listens,
        )

    private fun TestScope.newFeed(
        store: PostStore = newStore(),
        account: AccountKey? = key,
    ): PostFeed =
        PostFeed(
            account = account,
            store = store,
            session = { session },
            scope = backgroundScope,
            log = diagnostics.log,
            send = {},
        )

    /** Collects the overrides of [feed], as a screen does, adding every emission to [emissions]. */
    private fun TestScope.collect(
        feed: PostFeed,
        emissions: MutableList<Map<String, Post>> = mutableListOf(),
    ) {
        backgroundScope.launch { feed.overrides.collect { emissions += it } }
        runCurrent()
    }

    /** Makes [listen] the shown listen of the author of [post]. */
    private fun TestScope.show() {
        fake.shown.value = mapOf(post.author.id to listen)
        runCurrent()
    }

    @Test
    fun `overlays the author's shown listen`() =
        runTest {
            val feed = newFeed()
            collect(feed)
            show()
            assertEquals(listen, feed.overlay(post).authorListen)
        }

    @Test
    fun `overlays nothing for an author without a listen`() =
        runTest {
            val feed = newFeed()
            collect(feed)
            show()
            assertNull(feed.overlay(post.copy(author = SampleData.author("7"))).authorListen)
        }

    @Test
    fun `asks for the author's listen when overlaying`() =
        runTest {
            assertNull(newFeed().overlay(post).authorListen)
            assertEquals(listOf(key to post.author.id), fake.requests)
        }

    @Test
    fun `a boost shows the original author's listen`() =
        runTest {
            val booster = SampleData.author("7")
            val boost = Boost(id = "b1", by = booster, createdAt = Instant.fromEpochSeconds(epochSeconds = 0))
            val feed = newFeed()
            collect(feed)
            show()
            assertEquals(listen, feed.overlay(post.copy(boost = boost)).authorListen)
            assertEquals(listOf(key to post.author.id), fake.requests)
        }

    @Test
    fun `emits again when the listens change`() =
        runTest {
            val emissions = mutableListOf<Map<String, Post>>()
            collect(newFeed(), emissions)
            val before = emissions.size
            show()
            assertEquals(before + 1, emissions.size)
        }

    @Test
    fun `drops a listen that is no longer shown`() =
        runTest {
            val feed = newFeed()
            collect(feed)
            show()
            assertEquals(listen, feed.overlay(post).authorListen)
            fake.shown.value = emptyMap()
            runCurrent()
            assertNull(feed.overlay(post).authorListen)
        }

    @Test
    fun `shows no listens without listens in the store`() =
        runTest {
            val favourited = post.copy(isFavourited = true)
            session.interactions.setFavourite = { _, _ -> Outcome.Success(favourited) }
            val feed = newFeed(store = newStore(listens = null))
            assertEquals(post, feed.overlay(post))
            feed.onPostAction(post, PostAction.ToggleFavourite)
            runCurrent()
            assertEquals(mapOf("1" to favourited), feed.overrides.first())
            assertEquals(favourited, feed.overlay(post))
        }

    @Test
    fun `asks nothing without an account`() =
        runTest {
            val feed = newFeed(account = null)
            collect(feed)
            show()
            assertNull(feed.overlay(post).authorListen)
            assertEquals(emptyList<Pair<AccountKey, String>>(), fake.requests)
        }
}
