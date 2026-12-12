package zone.thewired.droid.core.ui.post

import androidx.annotation.StringRes
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.model.Visibility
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

    /** Asks for fewer posts like this one in the Connected timeline, and hides it. */
    ShowLess(R.string.post_show_less_like_this),

    /** Opens the composer to edit the post. */
    Edit(R.string.post_edit),

    /** Pins the post to the reader's profile. */
    Pin(R.string.post_pin),

    /** Unpins the post from the reader's profile. */
    Unpin(R.string.post_unpin),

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
 * The overflow entries that apply to [post], in menu order: those for its address, if it has one, then show
 * less, for a post the Connected timeline picked, then those that depend on [isOwn], which says whether the
 * active account wrote it. [canEdit] says whether the account's server edits posts.
 */
internal fun postMenuItems(
    post: Post,
    isOwn: Boolean,
    canEdit: Boolean,
): List<PostMenuItem> =
    buildList {
        if (post.url != null) {
            add(PostMenuItem.CopyLink)
            add(PostMenuItem.Share)
            add(PostMenuItem.OpenInBrowser)
        }
        if (post.connectedReasons.isNotEmpty()) {
            add(PostMenuItem.ShowLess)
        }
        if (isOwn) {
            addAll(ownItems(post = post, canEdit = canEdit))
        } else {
            add(PostMenuItem.MuteAuthor)
            add(PostMenuItem.BlockAuthor)
            add(PostMenuItem.Report)
        }
    }

/**
 * The entries for the reader's own [post]: editing it, when [canEdit] and it has no poll (an edit would drop the
 * poll), pinning or unpinning it, unless it is a direct message, then deleting.
 */
private fun ownItems(
    post: Post,
    canEdit: Boolean,
): List<PostMenuItem> =
    buildList {
        if (canEdit && post.poll == null) {
            add(PostMenuItem.Edit)
        }
        if (post.visibility != Visibility.Direct) {
            add(if (post.isPinned) PostMenuItem.Unpin else PostMenuItem.Pin)
        }
        add(PostMenuItem.Delete)
    }
