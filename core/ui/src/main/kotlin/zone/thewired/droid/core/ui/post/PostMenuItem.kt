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

    /** Deletes the post, after asking. */
    Delete(R.string.post_delete),

    /** Mutes the post's author. */
    MuteAuthor(R.string.post_mute_author),

    /** Blocks the post's author, after asking. */
    BlockAuthor(R.string.post_block_author),

    /** Reports the post and its author, after asking why. */
    Report(R.string.post_report),
}

/**
 * The overflow entries that apply to [post], in menu order: those for its address, if it has one, then those
 * that depend on [isOwn], which says whether the active account wrote it.
 */
internal fun postMenuItems(
    post: Post,
    isOwn: Boolean,
): List<PostMenuItem> =
    buildList {
        if (post.url != null) {
            add(PostMenuItem.CopyLink)
            add(PostMenuItem.Share)
            add(PostMenuItem.OpenInBrowser)
        }
        if (isOwn) {
            add(PostMenuItem.Delete)
        } else {
            add(PostMenuItem.MuteAuthor)
            add(PostMenuItem.BlockAuthor)
            add(PostMenuItem.Report)
        }
    }
