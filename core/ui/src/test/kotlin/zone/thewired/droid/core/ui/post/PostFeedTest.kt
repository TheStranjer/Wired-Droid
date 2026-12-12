package zone.thewired.droid.core.ui.post

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.data.interactions.PostStore
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.EngagementKind
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.protocol.session.AccountSession
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.protocol.session.StreamEvent
import zone.thewired.droid.core.testing.FailureDiagnostics
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import zone.thewired.droid.core.ui.richtext.RichLink
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Tests what a post list does with the reader's taps. */
@OptIn(ExperimentalCoroutinesApi::class)
class PostFeedTest {
    @get:Rule
    val diagnostics = FailureDiagnostics()

    private val key = SampleData.accountKey()
    private val session = FakeAccountSession(key)
    private val api = session.interactions
    private val post = SampleData.post("1")
    private val favourited = post.copy(isFavourited = true)
    private val sent = mutableListOf<PostNavigationEvent>()
    private val mention = RichLink.Mention(url = "https://x/@lain", text = "@lain")

    private fun TestScope.newStore(): PostStore =
        PostStore(sessions = SessionProvider { session }, scope = backgroundScope, log = diagnostics.log)

    private fun TestScope.newFeed(
        store: PostStore = newStore(),
        account: AccountKey? = key,
        open: suspend () -> AccountSession? = { session },
    ): PostFeed =
        PostFeed(
            account = account,
            store = store,
            session = open,
            scope = backgroundScope,
            log = diagnostics.log,
            send = { sent += it },
        )

    private fun TestScope.tap(
        feed: PostFeed,
        action: PostAction,
        on: Post = post,
    ) {
        feed.onPostAction(on, action)
        runCurrent()
    }

    @Test
    fun `sends a favourite to the store`() =
        runTest {
            api.setFavourite = { _, _ -> Outcome.Success(favourited) }
            val feed = newFeed()
            tap(feed, PostAction.ToggleFavourite)
            assertEquals(listOf("setFavourite 1 true"), api.calls)
            assertTrue(feed.overlay(post).isFavourited)
            assertEquals(emptyList<PostNavigationEvent>(), sent)
        }

    @Test
    fun `sends boosts, bookmarks and reactions to the store`() =
        runTest {
            api.setBoost = { _, _ -> Outcome.Success(post) }
            api.setBookmark = { _, _ -> Outcome.Success(post) }
            api.setReaction = { _, _, _ -> Outcome.Success(post) }
            val feed = newFeed()
            tap(feed, PostAction.ToggleBoost)
            tap(feed, PostAction.ToggleBookmark)
            tap(feed, PostAction.ToggleReaction(emoji = "🔥", url = null))
            assertEquals(listOf("setBoost 1 true", "setBookmark 1 true", "setReaction 1 🔥 true"), api.calls)
            assertEquals(emptyList<PostNavigationEvent>(), sent)
        }

    @Test
    fun `votes through the store and lays the poll over the post`() =
        runTest {
            val voted = requireNotNull(post.poll).copy(hasVoted = true, ownVotes = listOf(0))
            session.publishing.vote = { _, _ -> Outcome.Success(voted) }
            val feed = newFeed()
            tap(feed, PostAction.Vote(listOf(0)))
            assertEquals(listOf("vote poll-1 [0]"), session.publishing.calls)
            assertEquals(voted, feed.overlay(post).poll)
        }

    @Test
    fun `shows the error of a failed change`() =
        runTest {
            api.setFavourite = { _, _ -> Outcome.Failure(SessionError.NotFound) }
            tap(newFeed(), PostAction.ToggleFavourite)
            assertEquals(listOf<PostNavigationEvent>(PostNavigationEvent.ShowError(SessionError.NotFound)), sent)
        }

    @Test
    fun `shows nothing for a skipped change`() =
        runTest {
            tap(newFeed(), PostAction.Vote(listOf(0)), on = post.copy(poll = null))
            assertEquals(emptyList<PostNavigationEvent>(), sent)
            assertEquals(emptyList<String>(), session.publishing.calls)
        }

    @Test
    fun `shows signed out without an account`() =
        runTest {
            val store = newStore()
            val feed = newFeed(store = store, account = null)
            feed.onPostAction(post, PostAction.ToggleFavourite)
            assertEquals(listOf<PostNavigationEvent>(PostNavigationEvent.ShowError(SessionError.Unauthorized)), sent)
            runCurrent()
            assertEquals(emptyList<String>(), api.calls)
            assertTrue("no session for the account" in diagnostics.log.entries.map { it.message })
            assertEquals(post, feed.overlay(post))
            assertEquals(emptyMap<String, Post>(), feed.overrides.first())
            feed.reconcile(listOf(post))
            assertEquals(emptyMap<String, Post>(), store.overrides(key).value)
        }

    @Test
    fun `turns navigation actions into events`() =
        runTest {
            val feed = newFeed()
            tap(feed, PostAction.OpenThread)
            tap(feed, PostAction.OpenAuthor(SampleData.author("7")))
            tap(feed, PostAction.Quote)
            tap(feed, PostAction.OpenEngagement(EngagementKind.Boosts))
            tap(feed, PostAction.OpenMedia(2))
            assertEquals(
                listOf(
                    PostNavigationEvent.OpenThread("1"),
                    PostNavigationEvent.OpenProfile("7"),
                    PostNavigationEvent.Quote("1"),
                    PostNavigationEvent.OpenEngagement("1", EngagementKind.Boosts),
                    PostNavigationEvent.OpenMedia("1", 2),
                ),
                sent,
            )
        }

    @Test
    fun `saving media is sent as an event`() =
        runTest {
            val feed = newFeed()
            tap(feed, PostAction.SaveMedia(0))
            tap(feed, PostAction.ShareMedia(0))
            assertEquals(
                listOf(
                    PostNavigationEvent.SaveMedia(post.media[0]),
                    PostNavigationEvent.ShareMedia(post.media[0]),
                ),
                sent,
            )
        }

    @Test
    fun `edit is sent as navigation`() =
        runTest {
            tap(newFeed(), PostAction.Edit)
            assertEquals(listOf<PostNavigationEvent>(PostNavigationEvent.Edit(post.id)), sent)
        }

    @Test
    fun `resolves a link through the account's search`() =
        runTest {
            session.search.resolveAccount = { Outcome.Success(SampleData.author("9")) }
            tap(newFeed(), PostAction.OpenLink(mention))
            assertEquals(listOf<PostNavigationEvent>(PostNavigationEvent.OpenProfile("9")), sent)
        }

    @Test
    fun `a link without a session shows signed out`() =
        runTest {
            tap(newFeed(open = { null }), PostAction.OpenLink(mention))
            assertEquals(listOf<PostNavigationEvent>(PostNavigationEvent.ShowError(SessionError.Unauthorized)), sent)
        }

    @Test
    fun `follows the store's changes`() =
        runTest {
            api.setFavourite = { _, _ -> Outcome.Success(favourited) }
            val feed = newFeed()
            tap(feed, PostAction.ToggleFavourite)
            assertEquals(favourited, feed.overrides.first()["1"])
        }

    @Test
    fun `hands fresh posts to the store`() =
        runTest {
            api.setFavourite = { _, _ -> Outcome.Success(favourited) }
            val feed = newFeed()
            tap(feed, PostAction.ToggleFavourite)
            feed.reconcile(listOf(post.copy(favouritesCount = 42)))
            assertEquals(42, feed.overlay(post).favouritesCount)
        }

    @Test
    fun `menu actions go to the menu handler`() =
        runTest {
            session.publishing.delete = { Outcome.Success(Unit) }
            tap(newFeed(), PostMenuAction.Delete)
            assertEquals(listOf("delete 1"), session.publishing.calls)
            assertEquals(listOf<PostNavigationEvent>(PostNavigationEvent.Notice(PostNotice.Deleted)), sent)
        }

    @Test
    fun `hides a post the reader sees less of until cleared`() =
        runTest {
            session.discovery.showLess = { Outcome.Success(Unit) }
            val feed = newFeed()
            tap(feed, PostMenuAction.ShowLess)
            assertEquals(setOf(post.id), feed.hidden.value)
            feed.clearHidden()
            assertEquals(emptySet<String>(), feed.hidden.value)
        }

    @Test
    fun `shows the account's deletions`() =
        runTest {
            val store =
                PostStore(
                    sessions = SessionProvider { session },
                    scope = backgroundScope,
                    log = diagnostics.log,
                    streamEvents = { flowOf(StreamEvent.PostDeleted("1")) },
                )
            val feed = newFeed(store = store)
            runCurrent()
            assertEquals(setOf("1"), feed.deleted.first())
        }

    @Test
    fun `follows no deletions without an account`() =
        runTest {
            val asked = mutableListOf<AccountKey>()
            val store =
                PostStore(
                    sessions = SessionProvider { session },
                    scope = backgroundScope,
                    log = diagnostics.log,
                    streamEvents = { followed ->
                        asked += followed
                        emptyFlow()
                    },
                )
            val feed = newFeed(store = store, account = null)
            runCurrent()
            assertEquals(emptySet<String>(), feed.deleted.first())
            assertEquals(emptyList<AccountKey>(), asked)
        }
}
