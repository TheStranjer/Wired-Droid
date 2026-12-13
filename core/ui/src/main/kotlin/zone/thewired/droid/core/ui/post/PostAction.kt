package zone.thewired.droid.core.ui.post

import zone.thewired.droid.core.model.Author
import zone.thewired.droid.core.model.EngagementKind
import zone.thewired.droid.core.model.Visibility
import zone.thewired.droid.core.ui.richtext.RichLink

/** Something the reader asked for on a post card; the screen decides what to do about it. */
public sealed interface PostAction {
    /** Open the post's thread. */
    public data object OpenThread : PostAction

    /** Open the profile of an author. */
    public data class OpenAuthor(
        /** The author whose avatar was tapped. */
        val author: Author,
    ) : PostAction

    /** Open the thread of the post this one quotes. */
    public data class OpenQuoted(
        /** The quoted post's id. */
        val postId: String,
    ) : PostAction

    /** Start a reply to the post. */
    public data object Reply : PostAction

    /** Start a post that quotes this one. */
    public data object Quote : PostAction

    /** Opens the composer to edit the reader's own post. */
    public data object Edit : PostAction

    /** Boost the post, or take the boost back. */
    public data object ToggleBoost : PostAction

    /** Favourite the post, or take the favourite back. */
    public data object ToggleFavourite : PostAction

    /** Bookmark the post, or remove the bookmark. */
    public data object ToggleBookmark : PostAction

    /** Add the reader's reaction with [emoji], or take it back when it is theirs. */
    public data class ToggleReaction(
        /** A Unicode emoji, or a custom emoji's shortcode without colons. */
        val emoji: String,
        /** The custom emoji's image, or null for a Unicode emoji. */
        val url: String?,
    ) : PostAction

    /** Show who favourited, boosted, quoted or reacted to the post. */
    public data class OpenEngagement(
        /** Which of them to show. */
        val kind: EngagementKind,
    ) : PostAction

    /** Open the media viewer. */
    public data class OpenMedia(
        /** The position of the tapped attachment in the post's media. */
        val index: Int,
    ) : PostAction

    /** Save one attachment's full-size file to shared storage. */
    public data class SaveMedia(
        /** The position of the attachment in the post's media. */
        val index: Int,
    ) : PostAction

    /** Share one attachment's full-size file. */
    public data class ShareMedia(
        /** The position of the attachment in the post's media. */
        val index: Int,
    ) : PostAction

    /** Open a link in the post's text. */
    public data class OpenLink(
        /** What was tapped. */
        val link: RichLink,
    ) : PostAction

    /** Cast a vote in the post's poll. */
    public data class Vote(
        /** The positions of the chosen options, in ascending order. */
        val choices: List<Int>,
    ) : PostAction
}

/** What a post's overflow menu asks of the server; [PostFeed] hands these to its menu handler. */
public sealed interface PostMenuAction : PostAction {
    /** Deletes the post; the reader has already confirmed. */
    public data object Delete : PostMenuAction

    /** Pins the post to the reader's profile, or unpins it when it is pinned. */
    public data object TogglePin : PostMenuAction

    /** Mutes the post's author. */
    public data object MuteAuthor : PostMenuAction

    /** Blocks the post's author; the reader has already confirmed. */
    public data object BlockAuthor : PostMenuAction

    /** Asks the server for fewer posts like this one in the Connected timeline, and hides it from the list. */
    public data object ShowLess : PostMenuAction

    /**
     * Reports the post and its author to the moderators, with the reader's [comment]; [isForwarded] also tells
     * the author's server.
     */
    public data class Report(
        /** What the reader wrote; may be empty. */
        val comment: String,
        /** Whether the report also goes to the author's server. */
        val isForwarded: Boolean,
    ) : PostMenuAction
}

/** What a moderator asks of a post from its menu; [PostModerationHandler] carries it out. */
public sealed interface PostModeration : PostMenuAction {
    /** Marks the post sensitive ([isSensitive]) or not. */
    public data class SetSensitive(
        /** Whether the post is to be sensitive. */
        val isSensitive: Boolean,
    ) : PostModeration

    /** Narrows the post to [visibility]. */
    public data class SetVisibility(
        /** The new visibility: unlisted or followers only. */
        val visibility: Visibility,
    ) : PostModeration

    /** Deletes the post as a moderator; the reader has already confirmed. */
    public data object Delete : PostModeration
}
