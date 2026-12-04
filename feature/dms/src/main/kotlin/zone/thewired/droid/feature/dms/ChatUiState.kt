package zone.thewired.droid.feature.dms

import androidx.compose.foundation.text.input.TextFieldState
import zone.thewired.droid.core.model.MediaAttachment
import zone.thewired.droid.core.ui.richtext.RichLink

/** What the chat screen shows besides the messages themselves. */
public data class ChatUiState(
    /** The id of the account that reads, to tell its messages from the others'; empty when the key is malformed. */
    val ownId: String = "",
    /** The other account's handle, or null when it is not known. */
    val handle: String? = null,
    /** Whether a message is on its way. */
    val isSending: Boolean = false,
    /** The active account's handle, shown in the header, or null when there is none. */
    val accountHandle: String? = null,
)

/** What the chat screen can ask for, bundled so the screen takes one parameter for them. */
internal data class ChatActions(
    /** The field the next message is typed in. */
    val draft: TextFieldState,
    /** Sends the draft. */
    val onSend: () -> Unit,
    /** Opens a link of a message. */
    val onLinkClick: (RichLink) -> Unit,
    /** Opens the file attached to a message. */
    val onOpenAttachment: (MediaAttachment) -> Unit,
    /** Opens the profile of the other account. */
    val onOpenParticipant: () -> Unit,
    /** Loads the newest messages again. */
    val onRefresh: () -> Unit,
    /** Leaves the chat. */
    val onBack: () -> Unit,
)
