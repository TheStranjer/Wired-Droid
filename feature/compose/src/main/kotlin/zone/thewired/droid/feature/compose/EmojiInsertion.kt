package zone.thewired.droid.feature.compose

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.ui.text.TextRange
import zone.thewired.droid.core.model.CustomEmoji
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

/** The most suggestions the composer offers at once. */
private const val SUGGESTION_LIMIT = 8

/** A `:fragment` at the end of the text, with nothing but the start or whitespace before the colon. */
private val SHORTCODE_PATTERN = Regex("""(?:^|\s):([A-Za-z0-9_+-]{2,})$""")

/** A `:fragment` being typed: its text without the colon and the index of the colon. */
internal data class ShortcodeQuery(
    /** The typed characters after the colon. */
    val fragment: String,
    /** The index of the colon in the text. */
    val start: Int,
)

/** The shortcode fragment being typed before [cursor] in [text], with where it starts, or null. */
internal fun shortcodeQuery(
    text: CharSequence,
    cursor: Int,
): ShortcodeQuery? {
    val match = SHORTCODE_PATTERN.find(text.subSequence(startIndex = 0, endIndex = cursor)) ?: return null
    val group = match.groups[1] ?: return null
    return ShortcodeQuery(fragment = group.value, start = group.range.first - 1)
}

/** Up to [limit] emoji for [fragment]: prefix matches first, then other matches, each in the server's order. */
internal fun suggestEmoji(
    emojis: List<CustomEmoji>,
    fragment: String,
    limit: Int = SUGGESTION_LIMIT,
): List<CustomEmoji> {
    val (prefixed, others) =
        emojis
            .filter { it.isVisibleInPicker && it.shortcode.contains(fragment, ignoreCase = true) }
            .partition { it.shortcode.startsWith(fragment, ignoreCase = true) }
    return (prefixed + others).take(limit)
}

/** Replaces the query typed in this field with `:shortcode: ` and moves the cursor after it. */
internal fun TextFieldState.completeShortcode(
    query: ShortcodeQuery,
    emoji: CustomEmoji,
) {
    edit {
        val completion = ":${emoji.shortcode}: "
        replace(start = query.start, end = selection.max, text = completion)
        selection = TextRange(query.start + completion.length)
    }
}
