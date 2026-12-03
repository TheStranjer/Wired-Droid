package zone.thewired.droid.feature.search

import zone.thewired.droid.core.model.EngagementKind
import zone.thewired.droid.core.protocol.session.SessionError
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SearchNavigationTest {
    private val calls = mutableListOf<String>()

    private val navigation =
        SearchNavigation(
            onOpenThread = { calls += "thread $it" },
            onOpenProfile = { calls += "profile $it" },
            onOpenMedia = { postId, index -> calls += "media $postId $index" },
            onCompose = { calls += "compose ${it ?: "new"}" },
            onQuote = { calls += "quote $it" },
            onOpenEngagement = { postId, kind -> calls += "engagement $postId $kind" },
            onOpenHashtag = { calls += "hashtag $it" },
        )

    @Test
    fun `sends the reader where an event says`() {
        val events =
            listOf(
                SearchEvent.OpenThread("1"),
                SearchEvent.OpenProfile("2"),
                SearchEvent.OpenMedia("3", 4),
                SearchEvent.Reply("5"),
                SearchEvent.Quote("9"),
                SearchEvent.OpenHashtag("wired"),
            )
        assertTrue(events.all { navigation.handle(it) })
        assertEquals(
            listOf("thread 1", "profile 2", "media 3 4", "compose 5", "quote 9", "hashtag wired"),
            calls,
        )
    }

    @Test
    fun `opens who engaged with a post`() {
        assertTrue(navigation.handle(SearchEvent.OpenEngagement("p1", EngagementKind.Boosts)))
        assertEquals(listOf("engagement p1 Boosts"), calls)
    }

    @Test
    fun `leaves web addresses and failures to the route`() {
        assertFalse(navigation.handle(SearchEvent.OpenUrl("https://example.com")))
        assertFalse(navigation.handle(SearchEvent.ShowError(SessionError.NotFound)))
        assertEquals(emptyList(), calls)
    }
}
