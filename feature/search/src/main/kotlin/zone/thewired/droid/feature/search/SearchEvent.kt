package zone.thewired.droid.feature.search

import zone.thewired.droid.core.model.EngagementKind
import zone.thewired.droid.core.protocol.session.SessionError

/** Something the search view model asks the screen to do once. */
public sealed interface SearchEvent {
    /** Open the thread of a post. */
    public data class OpenThread(
        /** The server's id for the post. */
        val postId: String,
    ) : SearchEvent

    /** Open the profile of an account. */
    public data class OpenProfile(
        /** The server's id for the account. */
        val accountId: String,
    ) : SearchEvent

    /** Open one attachment of a post full screen. */
    public data class OpenMedia(
        /** The server's id for the post that carries the media. */
        val postId: String,
        /** The position of the attachment among the post's media. */
        val index: Int,
    ) : SearchEvent

    /** Start a reply to a post. */
    public data class Reply(
        /** The server's id for the post to reply to. */
        val postId: String,
    ) : SearchEvent

    /** Start a post that quotes a post. */
    public data class Quote(
        /** The server's id for the post to quote. */
        val postId: String,
    ) : SearchEvent

    /** Show who favourited, boosted, quoted or reacted to a post. */
    public data class OpenEngagement(
        /** The post. */
        val postId: String,
        /** Which list to show. */
        val kind: EngagementKind,
    ) : SearchEvent

    /** Open a web address outside the app. */
    public data class OpenUrl(
        /** The address to open. */
        val url: String,
    ) : SearchEvent

    /** Open the timeline of a hashtag. */
    public data class OpenHashtag(
        /** The hashtag without its leading `#`. */
        val name: String,
    ) : SearchEvent

    /** Tell the reader that something failed. */
    public data class ShowError(
        /** Why it failed. */
        val error: SessionError,
    ) : SearchEvent
}
