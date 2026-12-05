package zone.thewired.droid.core.protocol

/**
 * A feature the UI can switch on for an account (decision 5).
 *
 * Capabilities describe what a server can do, never which software it runs:
 * screens check `capabilities.has(Capability.Polls)`, not a brand name. Each
 * protocol module decides which capabilities its servers have.
 */
public enum class Capability {
    /** Reacting to a post with a Unicode emoji. */
    EmojiReactions,

    /** Reacting to a post with a server's custom emoji. */
    CustomEmojiReactions,

    /** Quoting another post. */
    QuotePosting,

    /** Editing a post after it is published. */
    Editing,

    /** One-to-one chat messages outside the post timeline. */
    ChatMessages,

    /** Polls attached to posts. */
    Polls,

    /** Live updates over a streaming connection. */
    Streaming,

    /** Notifications grouped by the server. */
    GroupedNotifications,

    /** Posts visible only on the author's own server. */
    LocalOnlyPosts,

    /** A per-app settings store on the server, used to sync settings across devices. */
    SettingsStore,

    /** Addressing a reply's recipients alongside its text, so their handles need not be written into it. */
    ExplicitAddressing,

    /** Posts written in Markdown, which the server turns into formatted text. */
    MarkdownPosts,

    /** Posting and listing what an account listened to. */
    Scrobbles,

    /** Keeping the name of the app a listen was played in. */
    ScrobbleSource,

    /**
     * Content filters that group several keywords under one title, warn or hide, and that the server applies
     * itself.
     */
    FilterGroups,

    /**
     * A marker of the newest home timeline entry the account has seen, kept on the server and shared by its
     * clients.
     */
    HomeMarker,
}
