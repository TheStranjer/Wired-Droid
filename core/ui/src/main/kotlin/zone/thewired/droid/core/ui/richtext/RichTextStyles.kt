package zone.thewired.droid.core.ui.richtext

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily

/** The colours and faces [buildRichText] sets rich text in. */
internal data class RichTextStyles(
    /** The colour of links, mentions, hashtags, list markers and quote bars. */
    val linkColor: Color,
    /** The face of inline code; null keeps the surrounding face. */
    val codeFontFamily: FontFamily? = null,
)
