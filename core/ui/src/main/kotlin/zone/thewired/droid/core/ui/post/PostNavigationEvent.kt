package zone.thewired.droid.core.ui.post

import zone.thewired.droid.core.model.EngagementKind
import zone.thewired.droid.core.model.MediaAttachment
import zone.thewired.droid.core.protocol.session.SessionError

/** Something a post list asks its screen to do once. */
public sealed interface PostNavigationEvent {
    /** Open the thread of a post. */
    public data class OpenThread(
        /** The server's id for the post. */
        val postId: String,
    ) : PostNavigationEvent

    /** Open the profile of an account. */
    public data class OpenProfile(
        /** The server's id for the account. */
        val accountId: String,
    ) : PostNavigationEvent

    /** Open one attachment of a post full screen. */
    public data class OpenMedia(
        /** The server's id for the post that carries the media. */
        val postId: String,
        /** The position of the attachment among the post's media. */
        val index: Int,
    ) : PostNavigationEvent

    /** Save an attachment's full-size file to shared storage. */
    public data class SaveMedia(
        /** The attachment to save. */
        val media: MediaAttachment,
    ) : PostNavigationEvent

    /** Share an attachment's full-size file. */
    public data class ShareMedia(
        /** The attachment to share. */
        val media: MediaAttachment,
    ) : PostNavigationEvent

    /** Start a reply to a post. */
    public data class Reply(
        /** The server's id for the post to reply to. */
        val postId: String,
    ) : PostNavigationEvent

    /** Start a post that quotes a post. */
    public data class Quote(
        /** The server's id for the post to quote. */
        val postId: String,
    ) : PostNavigationEvent

    /** Opens the composer to edit the post with this id. */
    public data class Edit(
        /** The server's id for the post to edit. */
        val postId: String,
    ) : PostNavigationEvent

    /** Show who favourited, boosted, quoted or reacted to a post. */
    public data class OpenEngagement(
        /** The post. */
        val postId: String,
        /** Which list to show. */
        val kind: EngagementKind,
    ) : PostNavigationEvent

    /** Open a web address outside the app. */
    public data class OpenUrl(
        /** The address to open. */
        val url: String,
    ) : PostNavigationEvent

    /** Open the timeline of a hashtag. */
    public data class OpenHashtag(
        /** The hashtag without its leading `#`. */
        val name: String,
    ) : PostNavigationEvent

    /** Tell the reader that something failed. */
    public data class ShowError(
        /** Why it failed. */
        val error: SessionError,
    ) : PostNavigationEvent

    /** Tells the reader that something worked. */
    public data class Notice(
        /** What worked. */
        val notice: PostNotice,
    ) : PostNavigationEvent
}
