package zone.thewired.droid.protocol.activitypub.mapping

import zone.thewired.droid.core.model.LinkCard
import zone.thewired.droid.core.model.LinkCardKind
import zone.thewired.droid.protocol.activitypub.api.entity.CardEntity
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class CardMappingTest {
    private val entity =
        CardEntity(
            url = "https://example.org/article",
            title = "An article",
            description = "What it says",
            type = "link",
            image = "https://files.example.social/1.png",
            imageDescription = "A chart",
            providerName = "Example",
        )

    @Test
    fun `maps a card`() {
        val expected =
            LinkCard(
                url = "https://example.org/article",
                title = "An article",
                description = "What it says",
                imageUrl = "https://files.example.social/1.png",
                imageDescription = "A chart",
                providerName = "Example",
                kind = LinkCardKind.Link,
            )
        assertEquals(expected, entity.toLinkCard())
    }

    @Test
    fun `drops a card whose link is not a web address`() {
        assertNull(entity.copy(url = "javascript:alert(1)").toLinkCard())
        assertNull(entity.copy(url = "").toLinkCard())
    }

    @Test
    fun `keeps an http link but drops a plain http image`() {
        val card = entity.copy(url = "HTTP://example.org/a", image = "http://example.org/1.png").toLinkCard()
        assertEquals("HTTP://example.org/a", card?.url)
        assertNull(card?.imageUrl)
    }

    @Test
    fun `blank texts become null and titles are trimmed`() {
        val card =
            entity
                .copy(title = "  An article\n", description = " ", imageDescription = " ", providerName = "")
                .toLinkCard()
        assertEquals("An article", card?.title)
        assertEquals("", card?.description)
        assertNull(card?.imageDescription)
        assertNull(card?.providerName)
    }

    @Test
    fun `maps every kind`() {
        val expected =
            mapOf(
                "photo" to LinkCardKind.Photo,
                "video" to LinkCardKind.Video,
                "rich" to LinkCardKind.Rich,
                "LINK" to LinkCardKind.Link,
                "unknown" to LinkCardKind.Link,
            )
        for ((text, kind) in expected) {
            assertEquals(kind, text.toLinkCardKind(), text)
        }
    }
}
