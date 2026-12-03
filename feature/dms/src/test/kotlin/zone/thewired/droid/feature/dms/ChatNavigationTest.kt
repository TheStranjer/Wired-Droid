package zone.thewired.droid.feature.dms

import zone.thewired.droid.core.protocol.session.SessionError
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ChatNavigationTest {
    private val went = mutableListOf<String>()

    private val navigation =
        ChatNavigation(
            onOpenProfile = { went += "profile $it" },
            onOpenHashtag = { went += "hashtag $it" },
        )

    @Test
    fun `sends the reader where an event says`() {
        assertTrue(navigation.handle(ChatEvent.OpenProfile("2")))
        assertTrue(navigation.handle(ChatEvent.OpenHashtag("w")))
        assertEquals(listOf("profile 2", "hashtag w"), went)
    }

    @Test
    fun `leaves web addresses and failures to the screen`() {
        assertFalse(navigation.handle(ChatEvent.OpenUrl("https://x.example/p")))
        assertFalse(navigation.handle(ChatEvent.ShowError(SessionError.NotFound)))
        assertEquals(emptyList(), went)
    }
}
