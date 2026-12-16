package zone.thewired.droid.core.model

import kotlin.test.Test
import kotlin.test.assertEquals

class CustomEmojiTest {
    private val local = CustomEmoji(shortcode = "blobcat", url = "https://x.example/blobcat.png")

    @Test
    fun `reactionName is the shortcode for a local emoji`() {
        assertEquals("blobcat", local.reactionName)
    }

    @Test
    fun `reactionName adds the domain for a remote one`() {
        assertEquals("blobcat@misskey.test", local.copy(domain = "misskey.test").reactionName)
    }
}
