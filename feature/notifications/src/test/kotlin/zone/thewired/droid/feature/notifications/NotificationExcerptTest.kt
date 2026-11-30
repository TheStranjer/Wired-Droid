package zone.thewired.droid.feature.notifications

import zone.thewired.droid.core.model.CustomEmoji
import kotlin.test.Test
import kotlin.test.assertEquals

class NotificationExcerptTest {
    private val emoji = CustomEmoji(shortcode = "blobcat", url = "https://x.example/emoji/blobcat.png")

    @Test
    fun `flattens paragraphs, links, mentions, hashtags and emoji into one line`() {
        val html =
            """<p>Hi <span class="h-card">""" +
                """<a href="https://x.example/@lain" class="u-url mention">@<span>lain</span></a></span> """ +
                """<a href="https://x.example/tags/wired" class="mention hashtag" rel="tag">""" +
                """#<span>wired</span></a> :blobcat:</p>""" +
                """<p>see <a href="https://e.example/a">page</a><br>now</p>"""
        val post = NotificationFixtures.post(content = html).copy(emojis = listOf(emoji))
        assertEquals("Hi @lain #wired :blobcat: see page now", post.excerpt())
    }

    @Test
    fun `keeps a text that fits whole`() {
        val text = "a".repeat(EXCERPT_LENGTH)
        assertEquals(text, NotificationFixtures.post(content = "<p>$text</p>").excerpt())
    }

    @Test
    fun `cuts a longer text after 140 characters and marks the cut`() {
        val post = NotificationFixtures.post(content = "<p>${"a".repeat(EXCERPT_LENGTH + 1)}</p>")
        assertEquals("a".repeat(EXCERPT_LENGTH) + "…", post.excerpt())
    }

    @Test
    fun `does not leave a space in front of the cut mark`() {
        val post = NotificationFixtures.post(content = "<p>${"a".repeat(EXCERPT_LENGTH - 1)} bcd</p>")
        assertEquals("a".repeat(EXCERPT_LENGTH - 1) + "…", post.excerpt())
    }

    @Test
    fun `shows the content warning instead of the text it hides`() {
        val post = NotificationFixtures.post(content = "<p>secret</p>").copy(spoilerText = "  spoilers\nahead ")
        assertEquals("spoilers ahead", post.excerpt())
    }

    @Test
    fun `shows nothing for a post without text`() {
        assertEquals("", NotificationFixtures.post(content = "").excerpt())
    }
}
