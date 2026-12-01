package zone.thewired.droid.feature.compose

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.ui.text.TextRange
import zone.thewired.droid.core.ui.emoji.EmojiChoice

/** The text to insert for [this] choice: `:shortcode:` for a custom emoji, the emoji itself otherwise. */
internal fun EmojiChoice.insertText(): String = if (url != null) ":$emoji:" else emoji

/**
 * Replaces the selection of this field with [choice]'s text, with a space added before it unless it starts
 * the text or follows whitespace, and a space added after it unless whitespace follows; the cursor ends up
 * after everything inserted.
 */
internal fun TextFieldState.insertEmoji(choice: EmojiChoice) {
    edit {
        val start = selection.min
        val end = selection.max
        val chars = asCharSequence()
        val before = chars.getOrNull(start - 1)
        val after = chars.getOrNull(end)
        val spaceBefore = if (before == null || before.isWhitespace()) "" else " "
        val spaceAfter = if (after == null || !after.isWhitespace()) " " else ""
        val padded = spaceBefore + choice.insertText() + spaceAfter
        replace(start, end, padded)
        selection = TextRange(start + padded.length)
    }
}
