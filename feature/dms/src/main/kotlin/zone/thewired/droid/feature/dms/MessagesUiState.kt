package zone.thewired.droid.feature.dms

/** What the messages screen shows besides the lists themselves. */
public data class MessagesUiState(
    /** Whether the server has chats, so that there is something to switch between. */
    val hasChats: Boolean = false,
    /** The section shown. */
    val section: MessagesSection = MessagesSection.Conversations,
)

/** What the messages screen can ask for, bundled so the screen takes one parameter for them. */
internal data class MessagesActions(
    /** Switches to another section. */
    val onSelectSection: (MessagesSection) -> Unit,
    /** Opens the thread of the post with this id. */
    val onOpenThread: (postId: String) -> Unit,
    /** Opens the chat with this id. */
    val onOpenChat: (chatId: String) -> Unit,
    /** Opens the composer for a new direct message. */
    val onNewMessage: () -> Unit,
)
