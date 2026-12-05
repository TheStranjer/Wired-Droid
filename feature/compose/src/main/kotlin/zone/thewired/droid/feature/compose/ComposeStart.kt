package zone.thewired.droid.feature.compose

import kotlinx.coroutines.flow.update
import zone.thewired.droid.core.model.Visibility

/**
 * What the composer starts from: a new post, a reply or a quote, maybe direct and addressed to someone, or a
 * published post to edit.
 */
public data class ComposeStart(
    /** The id of the post being replied to, or null. */
    val replyToId: String? = null,
    /** The id of the post being quoted, or null. */
    val quoteId: String? = null,
    /** Whether the post starts as a direct message, seen only by the accounts it mentions. */
    val isDirect: Boolean = false,
    /** A handle such as `@lain@wired.test` that the text starts with, or null. */
    val mention: String? = null,
    /** The id of the reader's own post being edited, or null for a new post. */
    val editId: String? = null,
)

/**
 * Applies how [start] asks the draft to begin: direct visibility, and the mention as the start of an empty
 * text, which on its own is not worth keeping.
 */
internal fun ComposeViewModel.applyStart(start: ComposeStart) {
    if (start.isDirect) {
        mutableState.update { it.copy(visibility = Visibility.Direct) }
        debug("direct start")
    }
    val mention = start.mention ?: return
    prefillFields(mutableState.value.copy(text = "$mention "))
    debug("mention prefilled")
}
