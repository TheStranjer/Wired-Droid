package zone.thewired.droid.core.ui.post

import zone.thewired.droid.core.model.EngagementKind

/** Where a post list can send the reader; the app shell decides what each destination is. */
public data class PostNavigation(
    /** Opens the thread of the post with this id. */
    val onOpenThread: (postId: String) -> Unit,
    /** Opens the profile of the account with this id. */
    val onOpenProfile: (accountId: String) -> Unit,
    /** Opens one attachment of a post: the post's id and the attachment's position. */
    val onOpenMedia: (postId: String, index: Int) -> Unit,
    /** Opens the composer as a reply to the post with this id. */
    val onReply: (postId: String) -> Unit,
    /** Opens the composer to quote the post with this id. */
    val onQuote: (postId: String) -> Unit,
    /** Opens the list of who favourited, boosted, quoted or reacted to the post. */
    val onOpenEngagement: (postId: String, kind: EngagementKind) -> Unit,
    /** Opens the timeline of this hashtag, given without its leading `#`. */
    val onOpenHashtag: (name: String) -> Unit,
    /** Opens the composer to edit the reader's own post with this id. */
    val onEdit: (postId: String) -> Unit,
)

/**
 * Carries out [event] when it is about going somewhere, and says whether it was; web addresses, failures and
 * notices are not.
 */
public fun PostNavigation.handle(event: PostNavigationEvent): Boolean {
    when (event) {
        is PostNavigationEvent.OpenThread -> onOpenThread(event.postId)

        is PostNavigationEvent.OpenProfile -> onOpenProfile(event.accountId)

        is PostNavigationEvent.OpenMedia -> onOpenMedia(event.postId, event.index)

        is PostNavigationEvent.Reply -> onReply(event.postId)

        is PostNavigationEvent.Quote -> onQuote(event.postId)

        is PostNavigationEvent.Edit -> onEdit(event.postId)

        is PostNavigationEvent.OpenEngagement -> onOpenEngagement(event.postId, event.kind)

        is PostNavigationEvent.OpenHashtag -> onOpenHashtag(event.name)

        is PostNavigationEvent.OpenUrl, is PostNavigationEvent.ShowError, is PostNavigationEvent.Notice,
        is PostNavigationEvent.SaveMedia, is PostNavigationEvent.ShareMedia,
        -> return false
    }
    return true
}
