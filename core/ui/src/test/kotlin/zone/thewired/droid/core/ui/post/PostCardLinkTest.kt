package zone.thewired.droid.core.ui.post

import zone.thewired.droid.core.model.Quote
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PostCardLinkTest {
    private val fallback = PostFixtures.quoteFallback()

    @Test
    fun `has no card without one`() {
        assertNull(PostFixtures.post().shownCard())
    }

    @Test
    fun `keeps the card of a post that quotes nothing`() {
        assertEquals(fallback.card, fallback.shownCard())
    }

    @Test
    fun `drops the card the fallback link points at`() {
        assertNull(fallback.copy(quote = Quote.Shown(PostFixtures.quoted())).shownCard())
    }

    @Test
    fun `drops the card that points at the shown quoted post`() {
        val quoted = PostFixtures.quoted()
        val post =
            PostFixtures.post().copy(
                card = PostFixtures.card.copy(url = checkNotNull(quoted.url)),
                quote = Quote.Shown(quoted),
            )

        assertNull(post.shownCard())
    }

    @Test
    fun `drops the card of the fallback link when the quote is not shown`() {
        listOf(Quote.Pending, Quote.Removed, Quote.Hidden).forEach {
            assertNull(fallback.copy(quote = it).shownCard())
        }
    }

    @Test
    fun `keeps a card that points elsewhere`() {
        val post = PostFixtures.post().copy(card = PostFixtures.card, quote = Quote.Shown(PostFixtures.quoted()))

        assertEquals(PostFixtures.card, post.shownCard())
    }
}
