package zone.thewired.droid.feature.dms

import zone.thewired.droid.core.model.MediaAttachment
import zone.thewired.droid.core.ui.richtext.RichLink

/** What the chat screen shows besides the messages themselves. */
internal data class ChatUiState(
    /** The id of the account that reads, to tell its messages from the others'. */
    val ownId: String,
    /** The other account's handle, or null when it is not known. */
    val handle: String?,
    /** The text typed but not sent yet. */
    val draft: String,
    /** Whether a message is on its way. */
    val isSending: Boolean,
)

/** What the chat screen can ask for, bundled so the screen takes one parameter for them. */
internal data class ChatActions(
    /** Replaces the draft. */
    val onDraftChange: (String) -> Unit,
    /** Sends the draft. */
    val onSend: () -> Unit,
    /** Opens a link of a message. */
    val onLinkClick: (RichLink) -> Unit,
    /** Opens the file attached to a message. */
    val onOpenAttachment: (MediaAttachment) -> Unit,
)
