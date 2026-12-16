package zone.thewired.droid.core.emoji

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** How the data files are read. */
class EmojibaseDataTest {
    /** An emoji data file holding [entry], each one a JSON object. */
    private fun dataOf(vararg entry: String): String = entry.joinToString(prefix = "[", postfix = "]")

    @Test
    fun `reads a shortcode list and a single shortcode`() {
        val entries =
            dataOf(
                """{"hexcode":"1F44D","label":"thumbs up","unicode":"👍","group":1,"order":1,"tags":["yes"]}""",
                """{"hexcode":"1F6DE","label":"wheel","unicode":"🛞","group":5,"order":2}""",
            )
        val names = """{"1F44D":["+1","thumbsup"],"1F6DE":"wheel"}"""

        val parsed = parseEmoji(entries, names)

        assertEquals(listOf(listOf("+1", "thumbsup"), listOf("wheel")), parsed.map { it.shortcodes })
        assertEquals(listOf(listOf("yes"), emptyList()), parsed.map { it.keywords })
        assertEquals(listOf("thumbs up", "wheel"), parsed.map { it.name })
        assertEquals(listOf(EmojiGroup.PeopleBody, EmojiGroup.TravelPlaces), parsed.map { it.group })
    }

    @Test
    fun `drops entries without a group and the components`() {
        val entries =
            dataOf(
                """{"hexcode":"1F1E6","label":"regional indicator A","unicode":"🇦"}""",
                """{"hexcode":"1F3FB","label":"light skin tone","unicode":"🏻","group":2}""",
                """{"hexcode":"1F600","label":"grinning face","unicode":"😀","group":0}""",
            )

        assertEquals(listOf("😀"), parseEmoji(entries, "{}").map { it.emoji })
    }

    @Test
    fun `sorts by order`() {
        val entries =
            dataOf(
                """{"hexcode":"B","label":"b","unicode":"b","group":0,"order":2}""",
                """{"hexcode":"C","label":"c","unicode":"c","group":0}""",
                """{"hexcode":"A","label":"a","unicode":"a","group":0,"order":1}""",
            )

        assertEquals(listOf("a", "b", "c"), parseEmoji(entries, "{}").map { it.name })
    }

    @Test
    fun `keeps only the single-tone variants`() {
        val skins = dataOf("""{"unicode":"🤝🏻"}""", """{"unicode":"🫱🏻‍🫲🏼"}""", """{"unicode":"🧑🏿‍🤝‍🧑🏿"}""")
        val entries = dataOf("""{"hexcode":"1F91D","label":"handshake","unicode":"🤝","group":1,"skins":$skins}""")

        assertEquals(listOf("🤝🏻", "🧑🏿‍🤝‍🧑🏿"), parseEmoji(entries, "{}").single().skinTones)
    }

    @Test
    fun `groupAt maps every used number and nothing else`() {
        assertEquals(EmojiGroup.entries.toList(), (0..9).mapNotNull(::groupAt))
        assertNull(groupAt(2))
        assertNull(groupAt(-1))
        assertNull(groupAt(10))
    }
}
