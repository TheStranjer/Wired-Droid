package zone.thewired.droid.core.ui.emoji

import zone.thewired.droid.core.model.CustomEmoji
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PickerSectionTest {
    private val emojis =
        listOf(
            CustomEmoji(shortcode = "wiredcat", url = "https://x.test/wiredcat.png", category = "cats"),
            CustomEmoji(shortcode = "blobfox", url = "https://x.test/blobfox.png", category = "foxes"),
            CustomEmoji(shortcode = "plain", url = "https://x.test/plain.png"),
            CustomEmoji(shortcode = "tabby", url = "https://x.test/tabby.png", category = "cats"),
            CustomEmoji(shortcode = "secret", url = "https://x.test/secret.png", isVisibleInPicker = false),
            CustomEmoji(shortcode = "blank", url = "https://x.test/blank.png", category = " "),
        )

    private val standard = STANDARD_EMOJI.map { EmojiChoice(emoji = it, url = null) }

    @Test
    fun `groups custom emoji by category in first-seen order`() {
        val sections = pickerSections(emojis = emojis, query = "", isCustomAllowed = true)

        assertEquals(listOf<String?>("cats", "foxes", null, null), sections.map { it.title })
        assertEquals(
            listOf("wiredcat", "tabby"),
            sections.first().choices.map { it.emoji },
        )
    }

    @Test
    fun `files emoji without a category under custom`() {
        val sections = pickerSections(emojis = emojis, query = "", isCustomAllowed = true)

        val custom = sections[2]
        assertEquals(null, custom.title)
        assertEquals(
            listOf(EmojiChoice("plain", "https://x.test/plain.png"), EmojiChoice("blank", "https://x.test/blank.png")),
            custom.choices,
        )
    }

    @Test
    fun `leaves out emoji the server keeps out of the picker`() {
        val shortcodes = pickerSections(emojis, "", true).flatMap { it.choices }.map { it.emoji }

        assertTrue("secret" !in shortcodes)
    }

    @Test
    fun `puts the standard emoji last`() {
        val sections = pickerSections(emojis = emojis, query = "  ", isCustomAllowed = true)

        assertEquals(PickerSection(title = null, choices = standard), sections.last())
    }

    @Test
    fun `filters custom emoji by shortcode and drops the standard ones`() {
        val sections = pickerSections(emojis = emojis, query = " WIRED ", isCustomAllowed = true)

        assertEquals(
            listOf(
                PickerSection(title = "cats", choices = listOf(EmojiChoice("wiredcat", "https://x.test/wiredcat.png"))),
            ),
            sections,
        )
    }

    @Test
    fun `returns nothing when no emoji match`() {
        assertEquals(emptyList(), pickerSections(emojis = emojis, query = "zzz", isCustomAllowed = true))
    }

    @Test
    fun `returns only the standard section when custom emoji are not allowed`() {
        val sections = pickerSections(emojis = emojis, query = "", isCustomAllowed = false)

        assertEquals(listOf(PickerSection(title = null, choices = standard)), sections)
    }

    @Test
    fun `offers about fifty distinct standard emoji`() {
        assertEquals(48, STANDARD_EMOJI.size)
        assertEquals(STANDARD_EMOJI.size, STANDARD_EMOJI.toSet().size)
    }
}
