package zone.thewired.droid.feature.profile

import zone.thewired.droid.core.model.EngagementKind
import zone.thewired.droid.core.protocol.session.SessionError
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ProfileNavigationTest {
    private val calls = mutableListOf<String>()

    private val navigation =
        ProfileNavigation(
            onOpenThread = { calls += "thread $it" },
            onOpenProfile = { calls += "profile $it" },
            onOpenMedia = { postId, index -> calls += "media $postId $index" },
            onCompose = { calls += "compose ${it ?: "new"}" },
            onQuote = { calls += "quote $it" },
            onOpenEngagement = { postId, kind -> calls += "engagement $postId $kind" },
            onOpenHashtag = { calls += "hashtag $it" },
            onEditProfile = { calls += "edit" },
        )

    @Test
    fun `sends the reader where an event says`() {
        val events =
            listOf(
                ProfileEvent.OpenThread("1"),
                ProfileEvent.OpenProfile("2"),
                ProfileEvent.OpenMedia("3", 4),
                ProfileEvent.Reply("5"),
                ProfileEvent.Quote("9"),
                ProfileEvent.OpenHashtag("wired"),
                ProfileEvent.EditProfile,
            )
        assertTrue(events.all { navigation.handle(it) })
        assertEquals(
            listOf("thread 1", "profile 2", "media 3 4", "compose 5", "quote 9", "hashtag wired", "edit"),
            calls,
        )
    }

    @Test
    fun `opens who engaged with a post`() {
        assertTrue(navigation.handle(ProfileEvent.OpenEngagement("p1", EngagementKind.Boosts)))
        assertEquals(listOf("engagement p1 Boosts"), calls)
    }

    @Test
    fun `leaves web addresses and failures to the route`() {
        assertFalse(navigation.handle(ProfileEvent.OpenUrl("https://example.com")))
        assertFalse(navigation.handle(ProfileEvent.ShowError(SessionError.NotFound)))
        assertEquals(emptyList(), calls)
    }
}
