package zone.thewired.droid.feature.compose

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.ui.text.TextRange
import zone.thewired.droid.core.ui.emoji.EmojiChoice
import kotlin.test.Test
import kotlin.test.assertEquals

class EmojiInsertionTest {
    private val thumbsUp = EmojiChoice("👍", null)

    private fun insert(
        text: String,
        selection: TextRange,
        choice: EmojiChoice,
    ): TextFieldState = TextFieldState(text, initialSelection = selection).apply { insertEmoji(choice) }

    @Test
    fun `inserts a custom emoji as its shortcode into an empty field`() {
        val field = insert("", TextRange(0), EmojiChoice("wiredcat", "https://x.test/wiredcat.png"))

        assertEquals(":wiredcat: ", field.text.toString())
        assertEquals(TextRange(11), field.selection)
    }

    @Test
    fun `pads a Unicode emoji typed after text`() {
        val field = insert("hi", TextRange(2), thumbsUp)

        assertEquals("hi 👍 ", field.text.toString())
        assertEquals(TextRange(field.text.length), field.selection)
    }

    @Test
    fun `adds no space after whitespace but one before the next word`() {
        val field = insert("hi there", TextRange(3), thumbsUp)

        assertEquals("hi 👍 there", field.text.toString())
        assertEquals(TextRange(6), field.selection)
    }

    @Test
    fun `adds no space before whitespace that follows`() {
        val field = insert("hi there", TextRange(2), thumbsUp)

        assertEquals("hi 👍 there", field.text.toString())
    }

    @Test
    fun `replaces the selected text`() {
        val field = insert("hi big day", TextRange(3, 6), EmojiChoice("🎉", null))

        assertEquals("hi 🎉 day", field.text.toString())
    }

    @Test
    fun `reads a backwards selection the same way`() {
        val field = insert("hi big day", TextRange(6, 3), EmojiChoice("🎉", null))

        assertEquals("hi 🎉 day", field.text.toString())
    }
}
