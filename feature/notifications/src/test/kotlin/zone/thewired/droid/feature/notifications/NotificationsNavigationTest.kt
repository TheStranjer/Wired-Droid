package zone.thewired.droid.feature.notifications

import zone.thewired.droid.core.model.EngagementKind
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.testing.SampleData
import zone.thewired.droid.core.ui.post.PostAction
import zone.thewired.droid.core.ui.richtext.RichLink
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class NotificationsNavigationTest {
    private val went = mutableListOf<String>()

    private val navigation =
        NotificationsNavigation(
            onOpenThread = { went += "thread $it" },
            onOpenProfile = { went += "profile $it" },
            onOpenMedia = { postId, index -> went += "media $postId $index" },
            onReply = { went += "reply $it" },
            onQuote = { went += "quote $it" },
            onOpenEngagement = { postId, kind -> went += "engagement $postId $kind" },
            onOpenHashtag = { went += "hashtag $it" },
        )

    @Test
    fun `sends the reader where an event says`() {
        val events =
            listOf(
                NotificationsEvent.OpenThread("1"),
                NotificationsEvent.OpenProfile("2"),
                NotificationsEvent.OpenMedia("3", 4),
                NotificationsEvent.Reply("5"),
                NotificationsEvent.Quote("9"),
                NotificationsEvent.OpenHashtag("wired"),
            )
        assertTrue(events.all { navigation.handle(it) })
        assertEquals(listOf("thread 1", "profile 2", "media 3 4", "reply 5", "quote 9", "hashtag wired"), went)
    }

    @Test
    fun `changes of a post are no navigation`() {
        val post = SampleData.post("1")
        listOf(
            PostAction.ToggleBoost,
            PostAction.ToggleFavourite,
            PostAction.ToggleBookmark,
            PostAction.ToggleReaction(emoji = "👍", url = null),
            PostAction.Vote(choices = listOf(0)),
        ).forEach { action -> assertNull(action.toNavigationEvent(post)) }
    }

    @Test
    fun `links are answered elsewhere`() {
        val action = PostAction.OpenLink(RichLink.Url(url = "https://x.example/p"))
        assertNull(action.toNavigationEvent(SampleData.post("1")))
    }

    @Test
    fun `opening the quoted post opens its thread`() {
        assertEquals(
            NotificationsEvent.OpenThread(postId = "q1"),
            PostAction.OpenQuoted(postId = "q1").toNavigationEvent(SampleData.post("1")),
        )
    }

    @Test
    fun `leaves web addresses and failures to the screen`() {
        assertFalse(navigation.handle(NotificationsEvent.OpenUrl("https://x.example/p")))
        assertFalse(navigation.handle(NotificationsEvent.ShowError(SessionError.NotFound)))
        assertEquals(emptyList(), went)
    }

    @Test
    fun `quoting a post starts a quote of it`() {
        assertEquals(
            NotificationsEvent.Quote(postId = "1"),
            PostAction.Quote.toNavigationEvent(SampleData.post("1")),
        )
    }

    @Test
    fun `asking who engaged with a post opens that list`() {
        assertEquals(
            NotificationsEvent.OpenEngagement(postId = "1", kind = EngagementKind.Reactions),
            PostAction.OpenEngagement(EngagementKind.Reactions).toNavigationEvent(SampleData.post("1")),
        )
    }

    @Test
    fun `opens who engaged with a post`() {
        assertTrue(navigation.handle(NotificationsEvent.OpenEngagement("p1", EngagementKind.Boosts)))
        assertEquals(listOf("engagement p1 Boosts"), went)
    }
}
