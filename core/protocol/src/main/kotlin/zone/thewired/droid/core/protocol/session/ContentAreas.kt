package zone.thewired.droid.core.protocol.session

/**
 * The areas of a session that read and write posts.
 */
public interface ContentAreas {
    /** Reading timelines and threads. */
    public val timelines: TimelineApi

    /** Reading profiles and following accounts. */
    public val profiles: ProfileApi

    /** Reading notifications. */
    public val notifications: NotificationApi

    /** Searching. */
    public val search: SearchApi

    /** Listing the server's custom emoji. */
    public val emojis: EmojiApi

    /** Writing posts, uploading media and voting. */
    public val publishing: PublishingApi

    /** Favouriting, boosting, bookmarking and reacting. */
    public val interactions: InteractionApi

    /** Posting and listing what the account listened to. */
    public val scrobbles: ScrobbleApi

    /** The reader's content filters. */
    public val filters: FilterApi

    /** The reader's lists of accounts. */
    public val lists: ListApi
}
