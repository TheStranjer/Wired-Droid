package zone.thewired.droid.core.model

/**
 * What caused a notification.
 */
public enum class NotificationType {
    /** Someone mentioned the user in a post. */
    Mention,

    /** Someone boosted one of the user's posts. */
    Boost,

    /** Someone favourited one of the user's posts. */
    Favourite,

    /** Someone followed the user. */
    Follow,

    /** Someone asked to follow the user, who must approve it. */
    FollowRequest,

    /** A poll the user voted in or created has ended. */
    PollEnded,

    /** A post the user interacted with was edited. */
    PostEdited,

    /** Someone reacted to one of the user's posts with an emoji. */
    Reaction,

    /** A post by someone the user asked to be notified about. */
    NewPost,

    /** Someone quoted one of the user's posts. */
    Quote,

    /** Someone sent the user a chat message. */
    ChatMention,

    /** Any type this client does not know yet. */
    Other,
}
