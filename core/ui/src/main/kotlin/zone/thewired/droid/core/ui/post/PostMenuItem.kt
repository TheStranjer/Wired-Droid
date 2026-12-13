package zone.thewired.droid.core.ui.post

import androidx.annotation.StringRes
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.model.Visibility
import zone.thewired.droid.core.ui.R

/** One entry of a post's overflow menu, with the string resource that names it. */
internal enum class PostMenuItem(
    /** The entry's label. */
    @param:StringRes val label: Int,
    /** What a moderator's entry asks, or null for the reader's own entries. */
    val moderation: PostModeration? = null,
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

    /** Marks the post sensitive, as a moderator. */
    ModerateSensitive(
        label = R.string.post_moderate_sensitive,
        moderation = PostModeration.SetSensitive(isSensitive = true),
    ),

    /** Unmarks the post, as a moderator. */
    ModerateUnsensitive(
        label = R.string.post_moderate_unsensitive,
        moderation = PostModeration.SetSensitive(isSensitive = false),
    ),

    /** Makes the post unlisted, as a moderator. */
    ModerateUnlisted(
        label = R.string.post_moderate_unlisted,
        moderation = PostModeration.SetVisibility(visibility = Visibility.Unlisted),
    ),

    /** Makes the post followers-only, as a moderator. */
    ModerateFollowersOnly(
        label = R.string.post_moderate_followers,
        moderation = PostModeration.SetVisibility(visibility = Visibility.FollowersOnly),
    ),

    /** Deletes the post as a moderator, after asking. */
    ModerateDelete(label = R.string.post_moderate_delete, moderation = PostModeration.Delete),
}

/**
 * The overflow entries that apply to [post], in menu order: those for its address, if it has one, then show
 * less, for a post the Connected timeline picked, then those that depend on [isOwn], which says whether the
 * active account wrote it. [canEdit] says whether the account's server edits posts, and [canModerate] whether
 * the account may moderate other accounts' posts.
 */
internal fun postMenuItems(
    post: Post,
    isOwn: Boolean,
    canEdit: Boolean,
    canModerate: Boolean = false,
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
            if (canModerate) addAll(moderationItems(post))
        }
    }

/**
 * A moderator's entries for another account's [post]: mark or unmark it sensitive, narrow a public post to
 * unlisted, narrow a public or unlisted one to followers only, then delete.
 */
private fun moderationItems(post: Post): List<PostMenuItem> =
    buildList {
        add(if (post.isSensitive) PostMenuItem.ModerateUnsensitive else PostMenuItem.ModerateSensitive)
        if (post.visibility == Visibility.Public) add(PostMenuItem.ModerateUnlisted)
        if (post.visibility == Visibility.Public || post.visibility == Visibility.Unlisted) {
            add(PostMenuItem.ModerateFollowersOnly)
        }
        add(PostMenuItem.ModerateDelete)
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
