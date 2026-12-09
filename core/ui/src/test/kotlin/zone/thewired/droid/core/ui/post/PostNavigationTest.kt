package zone.thewired.droid.core.ui.post

import zone.thewired.droid.core.model.EngagementKind
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.testing.SampleData
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Tests which events [PostNavigation] carries out itself. */
class PostNavigationTest {
    private val went = mutableListOf<String>()

    private val navigation =
        PostNavigation(
            onOpenThread = { went += "thread $it" },
            onOpenProfile = { went += "profile $it" },
            onOpenMedia = { postId, index -> went += "media $postId $index" },
            onReply = { went += "reply $it" },
            onQuote = { went += "quote $it" },
            onOpenEngagement = { postId, kind -> went += "engagement $postId $kind" },
            onOpenHashtag = { went += "hashtag $it" },
            onEdit = { went += "edit $it" },
        )

    @Test
    fun `edit opens the editor`() {
        assertTrue(navigation.handle(PostNavigationEvent.Edit("7")))
        assertEquals(listOf("edit 7"), went)
    }

    @Test
    fun `carries out the events that are about going somewhere`() {
        val events =
            listOf(
                PostNavigationEvent.OpenThread("1"),
                PostNavigationEvent.OpenProfile("2"),
                PostNavigationEvent.OpenMedia("3", 1),
                PostNavigationEvent.Reply("4"),
                PostNavigationEvent.Quote("9"),
                PostNavigationEvent.OpenEngagement("p1", EngagementKind.Boosts),
                PostNavigationEvent.OpenHashtag("wired"),
            )
        events.forEach { assertTrue(navigation.handle(it)) }
        assertEquals(
            listOf(
                "thread 1",
                "profile 2",
                "media 3 1",
                "reply 4",
                "quote 9",
                "engagement p1 Boosts",
                "hashtag wired",
            ),
            went,
        )
    }

    @Test
    fun `saving and sharing media are not navigation`() {
        val media = SampleData.post("1").media.single()
        assertFalse(navigation.handle(PostNavigationEvent.SaveMedia(media)))
        assertFalse(navigation.handle(PostNavigationEvent.ShareMedia(media)))
        assertEquals(emptyList<String>(), went)
    }

    @Test
    fun `a notice is not navigation`() {
        assertFalse(navigation.handle(PostNavigationEvent.Notice(PostNotice.Deleted)))
        assertEquals(emptyList<String>(), went)
    }

    @Test
    fun `leaves web addresses and failures to the screen`() {
        assertFalse(navigation.handle(PostNavigationEvent.OpenUrl("https://x.example/p")))
        assertFalse(navigation.handle(PostNavigationEvent.ShowError(SessionError.NotFound)))
        assertEquals(emptyList<String>(), went)
    }
}
