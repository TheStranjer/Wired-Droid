package zone.thewired.droid.core.ui.richtext

import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.unit.em
import coil3.compose.AsyncImage

/** The width and height of an emoji, relative to the text around it. */
private val EMOJI_SIZE = 1.2.em

/** The inline slot that draws the emoji with inline content [id] from the image at [url]. */
internal fun emojiContent(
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
