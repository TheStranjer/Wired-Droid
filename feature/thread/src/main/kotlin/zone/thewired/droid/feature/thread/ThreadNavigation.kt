package zone.thewired.droid.feature.thread

import zone.thewired.droid.core.model.EngagementKind

/** Where a thread can send the reader; the app shell decides what each destination is. */
public data class ThreadNavigation(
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
)

/** Carries out [event] when it is about going somewhere, and says whether it was. */
internal fun ThreadNavigation.handle(event: ThreadEvent): Boolean {
    when (event) {
        is ThreadEvent.OpenThread -> onOpenThread(event.postId)
        is ThreadEvent.OpenProfile -> onOpenProfile(event.accountId)
        is ThreadEvent.OpenMedia -> onOpenMedia(event.postId, event.index)
        is ThreadEvent.Reply -> onReply(event.postId)
        is ThreadEvent.Quote -> onQuote(event.postId)
        is ThreadEvent.OpenEngagement -> onOpenEngagement(event.postId, event.kind)
        is ThreadEvent.OpenHashtag -> onOpenHashtag(event.name)
        is ThreadEvent.OpenUrl, is ThreadEvent.ShowError -> return false
    }
    return true
}
