package zone.thewired.droid.feature.compose

import zone.thewired.droid.core.model.Visibility

/** What the composer screen can ask for, bundled so the screen takes one parameter for them. */
internal data class ComposeActions(
    /** Replaces the text of the post. */
    val onTextChange: (String) -> Unit,
    /** Replaces the text of the content warning. */
    val onSpoilerChange: (String) -> Unit,
    /** Shows or hides the content warning field. */
    val onToggleSpoiler: () -> Unit,
    /** Picks who may see the post. */
    val onSelectVisibility: (Visibility) -> Unit,
    /** Publishes the post. */
    val onSend: () -> Unit,
    /** Leaves the composer without sending. */
    val onClose: () -> Unit,
)
