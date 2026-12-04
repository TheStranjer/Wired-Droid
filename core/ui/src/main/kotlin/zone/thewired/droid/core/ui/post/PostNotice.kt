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
}
