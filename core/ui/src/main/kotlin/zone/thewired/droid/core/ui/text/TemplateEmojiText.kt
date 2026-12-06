package zone.thewired.droid.core.ui.text

import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle

/** The place in a string resource where its one argument goes. */
private const val PLACEHOLDER = """%1${'$'}s"""

/**
 * [template] split around its one `%1$s`: the text before it and after it; the whole template before it when
 * it has none.
 */
internal fun splitTemplate(template: String): Pair<String, String> {
    val at = template.indexOf(PLACEHOLDER)
    if (at < 0) return template to ""
    return template.substring(startIndex = 0, endIndex = at) to template.substring(startIndex = at + PLACEHOLDER.length)
}

/**
 * [template] with [argument] in place of its `%1$s`, the argument drawn in [argumentColor] and the rest in [color].
 * Like [EmojiText], every `:shortcode:` of the argument found in [emojis] is drawn as that emoji's image.
 */
@Composable
internal fun TemplateEmojiText(
    template: String,
    argument: String,
    emojis: EmojiSet,
    argumentColor: Color,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    style: TextStyle = LocalTextStyle.current,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
) {
    val (annotated, urls) =
        remember(template, argument, emojis, argumentColor) {
            val (before, after) = splitTemplate(template)
            val (argumentAnnotated, argumentUrls) = buildEmojiText(argument, emojis.items)
            val text =
                buildAnnotatedString {
                    append(before)
                    withStyle(SpanStyle(color = argumentColor)) { append(argumentAnnotated) }
                    append(after)
                }
            text to argumentUrls
        }
    AnnotatedEmojiText(
        annotated = annotated,
        slots = EmojiSlots(urls),
        modifier = modifier,
        style = style,
        color = color,
        maxLines = maxLines,
        overflow = overflow,
    )
}
