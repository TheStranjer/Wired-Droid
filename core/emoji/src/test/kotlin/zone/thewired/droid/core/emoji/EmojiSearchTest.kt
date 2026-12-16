package zone.thewired.droid.core.emoji

import kotlin.test.Test
import kotlin.test.assertEquals

/** How a query ranks what it finds. */
class EmojiSearchTest {
    private fun named(
        name: String,
        keywords: List<String> = emptyList(),
        shortcodes: List<String> = emptyList(),
    ): UnicodeEmoji =
        UnicodeEmoji(
            emoji = name,
            name = name,
            group = EmojiGroup.Objects,
            keywords = keywords,
            shortcodes = shortcodes,
            skinTones = emptyList(),
        )

    private fun List<UnicodeEmoji>.names(query: String): List<String> = search(query).map { it.name }

    @Test
    fun `an exact name ranks above a prefix, which ranks above a substring`() {
        val list = listOf(named("pinwheel"), named("wheelchair"), named("wheel"), named("moon"))

        assertEquals(listOf("wheel", "wheelchair", "pinwheel"), list.names("wheel"))
    }

    @Test
    fun `shortcodes and keywords are searched too`() {
        val list =
            listOf(
                named("tyre", keywords = listOf("wheel")),
                named("helm", shortcodes = listOf("big_wheel")),
                named("cart", shortcodes = listOf("wheel_cart")),
                named("disc", shortcodes = listOf("wheel")),
            )

        assertEquals(listOf("disc", "cart", "tyre", "helm"), list.names("wheel"))
    }

    @Test
    fun `ties keep the list's order`() {
        val list = listOf(named("wheel two"), named("wheel one"))

        assertEquals(listOf("wheel two", "wheel one"), list.names(" :Wheel: "))
    }

    @Test
    fun `colons alone find nothing`() {
        assertEquals(emptyList(), listOf(named("wheel")).names("::"))
    }
}
