package zone.thewired.droid.core.ui.richtext

import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.em
import coil3.compose.AsyncImage
import zone.thewired.droid.core.designsystem.theme.WiredTheme

/** The width and height of an emoji, relative to the text around it. */
private val EMOJI_SIZE = 1.2.em

/**
 * Draws the parsed post [content] as text in the given [style].
 *
 * Links, mentions and hashtags are clickable and exposed to TalkBack as links;
 * each one calls [onLinkClick] with what was tapped. Custom emoji are drawn
 * inline as images.
 */
@Composable
public fun RichText(
    content: RichContent,
    onLinkClick: (RichLink) -> Unit,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.bodyLarge,
) {
    val linkColor = WiredTheme.colors.accent
    val currentOnLinkClick by rememberUpdatedState(onLinkClick)
    val built = remember(content, linkColor) { buildRichText(content.nodes, linkColor) { currentOnLinkClick(it) } }
    val (annotated, emojis) = built
    val inlineContent = remember(emojis) { emojis.mapValues { (id, url) -> emojiContent(id, url) } }
    Text(
        text = annotated,
        inlineContent = inlineContent,
        style = style,
        color = WiredTheme.colors.foreground,
        modifier = modifier,
    )
}

/** The inline slot that draws the emoji with inline content [id] from the image at [url]. */
private fun emojiContent(
    id: String,
    url: String,
): InlineTextContent {
    val description = ":" + id.removePrefix(EMOJI_ID_PREFIX) + ":"
    return InlineTextContent(
        placeholder =
            Placeholder(
                width = EMOJI_SIZE,
                height = EMOJI_SIZE,
                placeholderVerticalAlign = PlaceholderVerticalAlign.TextCenter,
            ),
    ) {
        AsyncImage(model = url, contentDescription = description)
    }
}
