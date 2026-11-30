package zone.thewired.droid.feature.dms

/** The two kinds of private messages a server can offer, shown one at a time (decision 13). */
public enum class MessagesSection {
    /** Threads of direct-visibility posts, which every server has. */
    Conversations,

    /** One-to-one chats, on servers with the chat capability. */
    Chats,
}
