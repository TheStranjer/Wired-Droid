package zone.thewired.droid.core.ui.emoji

import kotlin.test.Test
import kotlin.test.assertEquals

class PickerTabsTest {
    private fun section(size: Int) =
        PickerSection(
            heading = PickerHeading.Matches,
            choices = List(size) { EmojiChoice(emoji = "$it", url = null) },
        )

    @Test
    fun `sectionStarts counts each heading and its cells`() {
        assertEquals(listOf(0, 3, 4), sectionStarts(listOf(section(2), section(0), section(3))))
    }

    @Test
    fun `sectionAt finds the section in view`() {
        val found = listOf(0, 2, 3, 5, 100).map { sectionAt(listOf(0, 3, 4), it) }

        assertEquals(listOf(0, 0, 1, 2, 2), found)
    }

    @Test
    fun `sectionAt with no sections is 0`() {
        assertEquals(0, sectionAt(emptyList(), 5))
    }
}
