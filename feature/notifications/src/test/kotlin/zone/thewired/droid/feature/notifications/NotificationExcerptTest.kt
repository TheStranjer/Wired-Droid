package zone.thewired.droid.feature.notifications

import zone.thewired.droid.core.model.CustomEmoji
import kotlin.test.Test
import kotlin.test.assertEquals

class NotificationExcerptTest {
    private val emoji = CustomEmoji(shortcode = "blobcat", url = "https://x.example/emoji/blobcat.png")

    @Test
    fun `previews a post's text, or its content warning when it has one`() {
        val post = NotificationFixtures.post(content = "<p>secret :blobcat:</p>").copy(emojis = listOf(emoji))
        assertEquals("secret :blobcat:", post.excerpt())
        assertEquals("spoilers", post.copy(spoilerText = "spoilers").excerpt())
    }
}
