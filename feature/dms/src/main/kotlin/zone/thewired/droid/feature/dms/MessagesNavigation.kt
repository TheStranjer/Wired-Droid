package zone.thewired.droid.feature.dms

/** Where the messages list can send the reader; the app shell decides what each destination is. */
public data class MessagesNavigation(
    /** Opens the thread of the post with this id. */
    val onOpenThread: (postId: String) -> Unit,
    /** Opens the chat with this id. */
    val onOpenChat: (chatId: String) -> Unit,
    /** Opens the composer for a new direct message. */
    val onNewMessage: () -> Unit,
)
