package zone.thewired.droid.feature.timeline

import zone.thewired.droid.core.model.EngagementKind
import zone.thewired.droid.core.protocol.session.SessionError

/** Something the timeline's view model asks the screen to do once. */
public sealed interface TimelineEvent {
    /** Open the thread of a post. */
    public data class OpenThread(
        /** The server's id for the post. */
        val postId: String,
    ) : TimelineEvent

    /** Open the profile of an account. */
    public data class OpenProfile(
        /** The server's id for the account. */
        val accountId: String,
    ) : TimelineEvent

    /** Open one attachment of a post full screen. */
    public data class OpenMedia(
        /** The server's id for the post that carries the media. */
        val postId: String,
        /** The position of the attachment among the post's media. */
        val index: Int,
    ) : TimelineEvent

    /** Start a reply to a post. */
    public data class Reply(
        /** The server's id for the post to reply to. */
        val postId: String,
    ) : TimelineEvent

    /** Start a post that quotes a post. */
    public data class Quote(
        /** The server's id for the post to quote. */
        val postId: String,
    ) : TimelineEvent

    /** Show who favourited, boosted, quoted or reacted to a post. */
    public data class OpenEngagement(
        /** The post. */
        val postId: String,
        /** Which list to show. */
        val kind: EngagementKind,
    ) : TimelineEvent

    /** Open a web address outside the app. */
    public data class OpenUrl(
        /** The address to open. */
        val url: String,
    ) : TimelineEvent

    /** Open the timeline of a hashtag. */
    public data class OpenHashtag(
        /** The hashtag without its leading `#`. */
        val name: String,
    ) : TimelineEvent

    /** Tell the reader that something failed. */
    public data class ShowError(
        /** Why it failed. */
        val error: SessionError,
    ) : TimelineEvent
}
