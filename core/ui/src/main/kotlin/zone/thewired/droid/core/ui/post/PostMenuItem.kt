package zone.thewired.droid.core.ui.post

import androidx.annotation.StringRes
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.ui.R

/** One entry of a post's overflow menu, with the string resource that names it. */
internal enum class PostMenuItem(
    /** The entry's label. */
    @param:StringRes val label: Int,
) {
    /** Puts the post's address on the clipboard. */
    CopyLink(R.string.post_copy_link),

    /** Offers the post's address to other apps. */
    Share(R.string.post_share),

    /** Opens the post's address in the browser. */
    OpenInBrowser(R.string.post_open_in_browser),
}

/** The overflow entries that apply to [post], in menu order; empty when nothing applies. */
internal fun postMenuItems(post: Post): List<PostMenuItem> =
    if (post.url == null) {
        emptyList()
    } else {
        listOf(PostMenuItem.CopyLink, PostMenuItem.Share, PostMenuItem.OpenInBrowser)
    }
