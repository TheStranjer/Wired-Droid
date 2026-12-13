package zone.thewired.droid.core.ui.richtext

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import zone.thewired.droid.core.designsystem.theme.WiredTheme

/**
 * Draws the parsed post [content] as text in the given [style].
 *
 * Bold, italic, underlined and struck-through runs are drawn as such, and inline
 * code in the monospace face of the theme's labels. Links, mentions and
 * hashtags are clickable and exposed to TalkBack as links; each one calls
 * [onLinkClick] with what was tapped. Custom emoji are drawn inline as images.
 * Quoted passages are indented behind an accent bar, headings are bold and
 * larger, and code blocks keep their lines in the monospace face on a panel colour.
 * The text stops after [maxLines] lines and shows [overflow] where it was cut.
 */
@Composable
public fun RichText(
    content: RichContent,
    onLinkClick: (RichLink) -> Unit,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.bodyLarge,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
) {
    val styles =
        RichTextStyles(
            linkColor = WiredTheme.colors.accent,
            codeFontFamily = MaterialTheme.typography.labelLarge.fontFamily,
            headingFontFamily = MaterialTheme.typography.titleMedium.fontFamily,
            codeBackground = WiredTheme.colors.barBackground,
        )
    val currentOnLinkClick by rememberUpdatedState(onLinkClick)
    val built = remember(content, styles) { buildRichText(content.nodes, styles) { currentOnLinkClick(it) } }
    val (annotated, emojis) = built
    val inlineContent = remember(emojis) { emojis.mapValues { (id, url) -> emojiContent(id, url) } }
    Text(
        text = annotated,
        inlineContent = inlineContent,
        style = style,
        color = WiredTheme.colors.foreground,
        maxLines = maxLines,
        overflow = overflow,
        modifier = modifier,
    )
}
