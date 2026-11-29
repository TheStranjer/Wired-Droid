package zone.thewired.droid.core.ui.richtext

import androidx.compose.runtime.Immutable
import zone.thewired.droid.core.richtext.RichNode

/**
 * The parsed nodes of one post, bio or other rich text, as one stable value.
 *
 * Compose cannot tell that a plain [List] never changes, so [RichText] takes
 * this wrapper to skip redrawing when the content is the same.
 */
@Immutable
public data class RichContent(
    /** The nodes to draw, in order; the list is never changed after it is wrapped. */
    val nodes: List<RichNode>,
)
