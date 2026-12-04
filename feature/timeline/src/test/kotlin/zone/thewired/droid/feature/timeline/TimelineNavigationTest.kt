package zone.thewired.droid.feature.timeline

import zone.thewired.droid.core.model.EngagementKind
import zone.thewired.droid.core.protocol.session.SessionError
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class TimelineNavigationTest {
    private val calls = mutableListOf<String>()

    private val navigation =
        TimelineNavigation(
            onOpenThread = { calls += "thread $it" },
            onOpenProfile = { calls += "profile $it" },
            onOpenMedia = { postId, index -> calls += "media $postId $index" },
            onCompose = { calls += "compose ${it ?: "new"}" },
            onQuote = { calls += "quote $it" },
            onOpenEngagement = { postId, kind -> calls += "engagement $postId $kind" },
            onOpenHashtag = { calls += "hashtag $it" },
            onScrobble = {},
        )

    @Test
    fun `sends the reader where an event says`() {
        val events =
            listOf(
                TimelineEvent.OpenThread("1"),
                TimelineEvent.OpenProfile("2"),
                TimelineEvent.OpenMedia("3", 4),
                TimelineEvent.Reply("5"),
                TimelineEvent.Quote("9"),
                TimelineEvent.OpenHashtag("wired"),
            )
        assertTrue(events.all { navigation.handle(it) })
        assertEquals(
            listOf("thread 1", "profile 2", "media 3 4", "compose 5", "quote 9", "hashtag wired"),
            calls,
        )
    }

    @Test
    fun `opens who engaged with a post`() {
        assertTrue(navigation.handle(TimelineEvent.OpenEngagement("p1", EngagementKind.Boosts)))
        assertEquals(listOf("engagement p1 Boosts"), calls)
    }

    @Test
    fun `leaves web addresses and failures to the route`() {
        assertFalse(navigation.handle(TimelineEvent.OpenUrl("https://example.com")))
        assertFalse(navigation.handle(TimelineEvent.ShowError(SessionError.NotFound)))
        assertEquals(emptyList(), calls)
    }
}
