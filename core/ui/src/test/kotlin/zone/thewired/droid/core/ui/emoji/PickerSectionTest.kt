package zone.thewired.droid.core.ui.emoji

import zone.thewired.droid.core.emoji.EmojiGroup
import zone.thewired.droid.core.emoji.UnicodeEmoji
import zone.thewired.droid.core.model.CustomEmoji
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PickerSectionTest {
    private val emojis =
        listOf(
            CustomEmoji(shortcode = "wiredcat", url = "https://x.test/wiredcat.png", category = "cats"),
            CustomEmoji(shortcode = "plain", url = "https://x.test/plain.png"),
            CustomEmoji(shortcode = "tabby", url = "https://x.test/tabby.png", category = "cats"),
            CustomEmoji(shortcode = "secret", url = "https://x.test/secret.png", isVisibleInPicker = false),
            CustomEmoji(shortcode = "blank", url = "https://x.test/blank.png", category = " "),
        )

    private val tones = listOf("👋🏻", "👋🏿")

    private val unicode =
        listOf(
            unicodeEmoji("😀", "grinning face", EmojiGroup.SmileysEmotion),
            unicodeEmoji(emoji = "👋", name = "waving hand", group = EmojiGroup.PeopleBody, skinTones = tones),
            unicodeEmoji("🛞", "wheel", EmojiGroup.TravelPlaces),
            unicodeEmoji("☸️", "wheel of dharma", EmojiGroup.Symbols),
        )

    private val standardHeadings =
        listOf(
            EmojiGroup.SmileysEmotion,
            EmojiGroup.PeopleBody,
            EmojiGroup.TravelPlaces,
            EmojiGroup.Symbols,
        ).map { PickerHeading.Standard(it) }

    private val recent =
        listOf(
            EmojiChoice("wheel", "https://x.test/wheel.png"),
            EmojiChoice("🔥", null),
        )

    private fun unicodeEmoji(
        emoji: String,
        name: String,
        group: EmojiGroup,
        skinTones: List<String> = emptyList(),
    ) = UnicodeEmoji(
        emoji = emoji,
        name = name,
        group = group,
        keywords = emptyList(),
        shortcodes = emptyList(),
        skinTones = skinTones,
    )

    private fun sections(
        query: String,
        isCustomAllowed: Boolean = true,
        recent: List<EmojiChoice> = emptyList(),
    ) = pickerSections(
        emojis = emojis,
        recent = recent,
        unicode = unicode,
        query = query,
        isCustomAllowed = isCustomAllowed,
    )

    @Test
    fun `recent emoji come first while the query is blank`() {
        val sections = sections(" ", recent = recent)

        assertEquals(PickerSection(PickerHeading.Recent, recent), sections.first())
        assertEquals(
            listOf(PickerHeading.Custom("cats"), PickerHeading.Custom(null)) + standardHeadings,
            sections.drop(1).map { it.heading },
        )
    }

    @Test
    fun `recent emoji are left out while searching`() {
        val sections = sections("wheel", recent = recent)

        assertEquals(listOf<PickerHeading>(PickerHeading.Matches), sections.map { it.heading })
    }

    @Test
    fun `recent custom emoji are left out where custom is not allowed`() {
        val sections = sections("", isCustomAllowed = false, recent = recent)

        assertEquals(PickerSection(PickerHeading.Recent, listOf(EmojiChoice("🔥", null))), sections.first())
        assertEquals(
            standardHeadings,
            sections("", isCustomAllowed = false, recent = recent.take(1)).map { it.heading },
        )
    }

    @Test
    fun `a blank query gives the custom groups then every standard group in order`() {
        val sections = sections("  ")

        assertEquals(
            listOf(PickerHeading.Custom("cats"), PickerHeading.Custom(null)) + standardHeadings,
            sections.map { it.heading },
        )
        assertEquals(listOf("wiredcat", "tabby"), sections[0].choices.map { it.emoji })
        assertEquals(listOf("plain", "blank"), sections[1].choices.map { it.emoji })
    }

    @Test
    fun `a query finds custom emoji by shortcode and by category`() {
        val wiredcat = EmojiChoice("wiredcat", "https://x.test/wiredcat.png")
        val tabby = EmojiChoice("tabby", "https://x.test/tabby.png")

        assertEquals(
            listOf(PickerSection(PickerHeading.Custom("cats"), listOf(wiredcat))),
            sections(" WIRED "),
        )
        assertEquals(
            listOf(PickerSection(PickerHeading.Custom("cats"), listOf(wiredcat, tabby))),
            sections("CATS"),
        )
    }

    @Test
    fun `a query finds unicode emoji best first`() {
        val sections = sections("wheel")

        assertEquals(listOf<PickerHeading>(PickerHeading.Matches), sections.map { it.heading })
        assertEquals(listOf("🛞", "☸️"), sections.single().choices.map { it.emoji })
    }

    @Test
    fun `unicode choices carry name and skin tones`() {
        val people = sections("").single { it.heading == PickerHeading.Standard(EmojiGroup.PeopleBody) }

        assertEquals(
            listOf(EmojiChoice(emoji = "👋", url = null, name = "waving hand", skinTones = tones)),
            people.choices,
        )
    }

    @Test
    fun `leaves out emoji the server keeps out of the picker`() {
        val shortcodes = sections("").flatMap { it.choices }.map { it.emoji }

        assertTrue("secret" !in shortcodes)
    }

    @Test
    fun `leaves out custom emoji where they are not allowed`() {
        val sections = sections("", isCustomAllowed = false)

        assertEquals(standardHeadings, sections.map { it.heading })
    }

    @Test
    fun `a query that finds nothing gives no sections`() {
        assertEquals(emptyList(), sections("zzzzqqq"))
    }
}
