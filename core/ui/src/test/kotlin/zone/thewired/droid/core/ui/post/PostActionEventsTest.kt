package zone.thewired.droid.core.ui.post

import kotlinx.coroutines.test.runTest
import org.junit.Rule
import zone.thewired.droid.core.model.EngagementKind
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.testing.FailureDiagnostics
import zone.thewired.droid.core.testing.SampleData
import zone.thewired.droid.core.testing.session.FakeSearchApi
import zone.thewired.droid.core.ui.richtext.RichLink
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertNull

/** Tests which events post actions and link taps become. */
class PostActionEventsTest {
    @get:Rule
    val diagnostics = FailureDiagnostics()

    private val post = SampleData.post("1")
    private val search = FakeSearchApi()
    private val mention = RichLink.Mention(url = MENTION_URL, text = "@lain")

    @Test
    fun `changes of a post are no navigation`() {
        val changes =
            listOf(
                PostAction.ToggleBoost,
                PostAction.ToggleFavourite,
                PostAction.ToggleBookmark,
                PostAction.ToggleReaction("🔥", null),
                PostAction.Vote(listOf(0)),
            )
        changes.forEach { assertNull(it.toNavigationEvent(post)) }
    }

    @Test
    fun `menu actions are not navigation`() {
        assertNull(PostMenuAction.Delete.toNavigationEvent(post))
    }

    @Test
    fun `links are answered elsewhere`() {
        assertNull(PostAction.OpenLink(mention).toNavigationEvent(post))
    }

    @Test
    fun `edit becomes an edit event`() {
        assertEquals(PostNavigationEvent.Edit(post.id), PostAction.Edit.toNavigationEvent(post))
    }

    @Test
    fun `navigation actions become their events`() {
        val expected =
            listOf(
                PostAction.OpenThread to PostNavigationEvent.OpenThread("1"),
                PostAction.OpenAuthor(SampleData.author("7")) to PostNavigationEvent.OpenProfile("7"),
                PostAction.OpenQuoted("q1") to PostNavigationEvent.OpenThread("q1"),
                PostAction.Reply to PostNavigationEvent.Reply("1"),
                PostAction.Quote to PostNavigationEvent.Quote("1"),
                PostAction.OpenEngagement(EngagementKind.Reactions) to
                    PostNavigationEvent.OpenEngagement("1", EngagementKind.Reactions),
                PostAction.OpenMedia(2) to PostNavigationEvent.OpenMedia("1", 2),
            )
        expected.forEach { (action, event) -> assertEquals(event, action.toNavigationEvent(post)) }
    }

    @Test
    fun `save and share media carry the full-size file`() {
        val first = post.media.single()
        val withMedia = post.copy(media = listOf(first, first.copy(id = "m2", url = "https://x/b.png")))
        val save = PostAction.SaveMedia(0).toNavigationEvent(withMedia)
        val share = PostAction.ShareMedia(1).toNavigationEvent(withMedia)
        assertEquals(PostNavigationEvent.SaveMedia(withMedia.media[0]), save)
        assertEquals(PostNavigationEvent.ShareMedia(withMedia.media[1]), share)
        val saved = assertIs<PostNavigationEvent.SaveMedia>(save).media
        assertEquals("https://example.com/media/1.png", saved.url)
        assertNotEquals(saved.previewUrl, saved.url)
    }

    @Test
    fun `save and share media out of range are no event`() {
        assertNull(PostAction.SaveMedia(5).toNavigationEvent(post))
        assertNull(PostAction.ShareMedia(-1).toNavigationEvent(post))
    }

    @Test
    fun `hashtags and web links need no server`() =
        runTest {
            val hashtag = RichLink.Hashtag(name = "wired", url = "https://x/tags/wired")
            val web = RichLink.Url("https://x.example/p")
            assertEquals(
                PostNavigationEvent.OpenHashtag("wired"),
                hashtag.toNavigationEvent(search = null, log = diagnostics.log),
            )
            assertEquals(
                PostNavigationEvent.OpenUrl("https://x.example/p"),
                web.toNavigationEvent(search = null, log = diagnostics.log),
            )
            assertEquals(emptyList<String>(), search.calls)
        }

    @Test
    fun `a mention opens the profile the server resolves`() =
        runTest {
            search.resolveAccount = { Outcome.Success(SampleData.author("9")) }
            assertEquals(PostNavigationEvent.OpenProfile("9"), mention.toNavigationEvent(search, diagnostics.log))
            assertEquals(listOf("resolveAccount $MENTION_URL"), search.calls)
            assertEquals(
                listOf("mention tapped, resolving", "mention resolved: Account(accountId=9)"),
                diagnostics.log.entries.map { it.message },
            )
        }

    @Test
    fun `a mention the server does not know opens its page`() =
        runTest {
            search.resolveAccount = { Outcome.Failure(SessionError.NotFound) }
            assertEquals(PostNavigationEvent.OpenUrl(MENTION_URL), mention.toNavigationEvent(search, diagnostics.log))
        }

    @Test
    fun `a mention that fails to resolve shows the error`() =
        runTest {
            search.resolveAccount = { Outcome.Failure(SessionError.Network("down")) }
            assertEquals(
                PostNavigationEvent.ShowError(SessionError.Network("down")),
                mention.toNavigationEvent(search, diagnostics.log),
            )
        }

    @Test
    fun `a mention without a session shows signed out`() =
        runTest {
            assertEquals(
                PostNavigationEvent.ShowError(SessionError.Unauthorized),
                mention.toNavigationEvent(search = null, log = diagnostics.log),
            )
        }

    private companion object {
        /** The page of the mentioned account. */
        const val MENTION_URL = "https://x/@lain"
    }
}
