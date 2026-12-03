package zone.thewired.droid.feature.thread

import zone.thewired.droid.core.model.EngagementKind
import zone.thewired.droid.core.protocol.session.SessionError
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ThreadNavigationTest {
    private val went = mutableListOf<String>()

    private val navigation =
        ThreadNavigation(
            onOpenThread = { went += "thread $it" },
            onOpenProfile = { went += "profile $it" },
            onOpenMedia = { postId, index -> went += "media $postId $index" },
            onReply = { went += "reply $it" },
            onQuote = { went += "quote $it" },
            onOpenEngagement = { postId, kind -> went += "engagement $postId $kind" },
            onOpenHashtag = { went += "hashtag $it" },
        )

    @Test
    fun `carries out the events that are about going somewhere`() {
        val events =
            listOf(
                ThreadEvent.OpenThread("1"),
                ThreadEvent.OpenProfile("2"),
                ThreadEvent.OpenMedia("3", 1),
                ThreadEvent.Reply("4"),
                ThreadEvent.Quote("9"),
                ThreadEvent.OpenHashtag("wired"),
            )
        assertTrue(events.all { navigation.handle(it) })
        assertEquals(listOf("thread 1", "profile 2", "media 3 1", "reply 4", "quote 9", "hashtag wired"), went)
    }

    @Test
    fun `opens who engaged with a post`() {
        assertTrue(navigation.handle(ThreadEvent.OpenEngagement("p1", EngagementKind.Boosts)))
        assertEquals(listOf("engagement p1 Boosts"), went)
    }

    @Test
    fun `leaves web addresses and failures to the screen`() {
        assertFalse(navigation.handle(ThreadEvent.OpenUrl("https://example.com")))
        assertFalse(navigation.handle(ThreadEvent.ShowError(SessionError.NotFound)))
        assertEquals(emptyList(), went)
    }
}
