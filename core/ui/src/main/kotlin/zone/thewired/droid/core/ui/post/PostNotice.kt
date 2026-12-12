package zone.thewired.droid.core.ui.post

import androidx.annotation.StringRes
import zone.thewired.droid.core.ui.R

/** A one-line message a post list shows after something worked. */
public enum class PostNotice(
    /** The message. */
    @param:StringRes public val message: Int,
) {
    /** The post was deleted. */
    Deleted(R.string.post_deleted),

    /** The post's author was muted. */
    AuthorMuted(R.string.post_author_muted),

    /** The post's author was blocked. */
    AuthorBlocked(R.string.post_author_blocked),

    /** The post and its author were reported. */
    Reported(R.string.post_reported),

    /** The post was pinned to the reader's profile. */
    Pinned(R.string.post_pinned),

    /** The post was unpinned from the reader's profile. */
    Unpinned(R.string.post_unpinned),

    /** The server was asked for fewer posts like the one hidden. */
    ShownLess(R.string.post_shown_less),
}
