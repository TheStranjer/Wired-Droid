package zone.thewired.droid.core.ui.text

import androidx.compose.runtime.Immutable
import zone.thewired.droid.core.model.CustomEmoji

/**
 * The custom emoji a text may use, as one stable value.
 *
 * Compose cannot tell that a plain [List] never changes, so [EmojiText] takes
 * this wrapper to skip redrawing when the emoji are the same.
 */
@Immutable
public data class EmojiSet(
    /** The emoji to draw, found by shortcode; the list is never changed after it is wrapped. */
    val items: List<CustomEmoji>,
)
