package zone.thewired.droid.core.ui.text

import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import zone.thewired.droid.core.model.CustomEmoji
import zone.thewired.droid.core.ui.richtext.EMOJI_ID_PREFIX
import zone.thewired.droid.core.ui.richtext.emojiContent

/** A `:shortcode:` in text; group 1 is the shortcode, which may be a remote one, `name@host`. */
private val SHORTCODE = Regex(":([A-Za-z0-9_+-]+(?:@[A-Za-z0-9.-]+)?):")

/**
 * [text] with every `:shortcode:` found in [emojis] drawn as that emoji's image, inline and sized to the
 * text; unknown shortcodes stay as written. For names and other plain (non-HTML) text.
 */
@Composable
public fun EmojiText(
    text: String,
    emojis: EmojiSet,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    color: Color = Color.Unspecified,
    fontWeight: FontWeight? = null,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
) {
    val (annotated, urls) = remember(text, emojis) { buildEmojiText(text, emojis.items) }
    AnnotatedEmojiText(
        annotated = annotated,
        slots = EmojiSlots(urls),
        modifier = modifier,
        style = style,
        color = color,
        fontWeight = fontWeight,
        maxLines = maxLines,
        overflow = overflow,
    )
}

/**
 * The inline slots of an emoji text, as one stable value.
 *
 * Compose cannot tell that a plain [Map] never changes, so the drawing code takes this wrapper.
 */
@Immutable
internal data class EmojiSlots(
    /** The address of the image to draw in each slot, by slot id; never changed after it is wrapped. */
    val urls: Map<String, String>,
)

/** Draws [annotated], with an inline image in each of the [slots]. */
@Composable
internal fun AnnotatedEmojiText(
    annotated: AnnotatedString,
    slots: EmojiSlots,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    color: Color = Color.Unspecified,
    fontWeight: FontWeight? = null,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
) {
    val inlineContent = remember(slots) { slots.urls.mapValues { (id, url) -> emojiContent(id, url) } }
    Text(
        text = annotated,
        modifier = modifier,
        color = color,
        fontWeight = fontWeight,
        overflow = overflow,
        maxLines = maxLines,
        inlineContent = inlineContent,
        style = style,
    )
}

/**
 * Turns the plain [text] into an [AnnotatedString] with an inline slot for each `:shortcode:` in [emojis].
 *
 * The returned map holds the id of each slot and the address of the image to draw there. Anything else,
 * including shortcodes not in [emojis], stays plain text.
 */
internal fun buildEmojiText(
    text: String,
    emojis: List<CustomEmoji>,
): Pair<AnnotatedString, Map<String, String>> {
    val urls = emojis.associate { it.shortcode to it.url }
    val used = linkedMapOf<String, String>()
    val annotated =
        buildAnnotatedString {
            var last = 0
            for (match in SHORTCODE.findAll(text)) {
                val shortcode = match.groupValues[1]
                val url = urls[shortcode] ?: continue
                append(text.substring(startIndex = last, endIndex = match.range.first))
                val id = EMOJI_ID_PREFIX + shortcode
                used[id] = url
                appendInlineContent(id = id, alternateText = match.value)
                last = match.range.last + 1
            }
            append(text.substring(startIndex = last))
        }
    return annotated to used
}
