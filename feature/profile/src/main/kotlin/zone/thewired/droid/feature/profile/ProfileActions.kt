package zone.thewired.droid.feature.profile

import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.protocol.session.AccountPostsFilter
import zone.thewired.droid.core.ui.post.PostAction
import zone.thewired.droid.core.ui.richtext.RichLink

/** What the profile screen can ask for, bundled so the screen takes one parameter for them. */
internal data class ProfileActions(
    /** Follows the account, or unfollows it. */
    val onToggleFollow: () -> Unit,
    /** Mutes the account, or unmutes it. */
    val onToggleMute: () -> Unit,
    /** Blocks the account, or unblocks it. */
    val onToggleBlock: () -> Unit,
    /** Opens the editor of the account's own profile. */
    val onEditProfile: () -> Unit,
    /** Opens the composer for a direct message to the account with this handle. */
    val onMessage: (handle: String) -> Unit,
    /** Opens the composer with a post that starts with this handle. */
    val onMention: (handle: String) -> Unit,
    /** Opens every listen of the account. */
    val onOpenListens: () -> Unit,
    /** Opens the followers or the follows of the account. */
    val onOpenFollowList: (kind: FollowListKind) -> Unit,
    /** Does something with a post, such as favouriting it. */
    val onAction: (Post, PostAction) -> Unit,
    /** Loads the profile again after it failed. */
    val onRetry: () -> Unit,
    /** Fetches the profile and its posts again. */
    val onRefresh: () -> Unit,
    /** Shows the account's posts that the picked filter lets through. */
    val onSelectFilter: (AccountPostsFilter) -> Unit,
    /** Follows a link of the bio or of a field. */
    val onLinkClick: (RichLink) -> Unit,
    /** Opens the image at this URL full screen, described as given. */
    val onOpenImage: (url: String, description: String) -> Unit = { _, _ -> },
    /** Opens the account's admin page, or null when there is none to open. */
    val onModerate: (() -> Unit)? = null,
)
