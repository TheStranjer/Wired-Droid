package zone.thewired.droid.feature.search

import zone.thewired.droid.core.model.EngagementKind

/** Where the search can send the reader; the app shell decides what each destination is. */
public data class SearchNavigation(
    /** Opens the thread of the post with this id. */
    val onOpenThread: (postId: String) -> Unit,
    /** Opens the profile of the account with this id. */
    val onOpenProfile: (accountId: String) -> Unit,
    /** Opens one attachment of a post: the post's id and the attachment's position. */
    val onOpenMedia: (postId: String, index: Int) -> Unit,
    /** Opens the composer, as a reply to the post with this id or, with null, as a new post. */
    val onCompose: (replyToId: String?) -> Unit,
    /** Opens the composer to quote the post with this id. */
    val onQuote: (postId: String) -> Unit,
    /** Opens the list of who favourited, boosted, quoted or reacted to the post. */
    val onOpenEngagement: (postId: String, kind: EngagementKind) -> Unit,
    /** Opens the timeline of this hashtag, given without its leading `#`. */
    val onOpenHashtag: (name: String) -> Unit,
)

/** Carries out [event] when it is about going somewhere, and says whether it was. */
internal fun SearchNavigation.handle(event: SearchEvent): Boolean {
    when (event) {
        is SearchEvent.OpenThread -> onOpenThread(event.postId)
        is SearchEvent.OpenProfile -> onOpenProfile(event.accountId)
        is SearchEvent.OpenMedia -> onOpenMedia(event.postId, event.index)
        is SearchEvent.Reply -> onCompose(event.postId)
        is SearchEvent.Quote -> onQuote(event.postId)
        is SearchEvent.OpenEngagement -> onOpenEngagement(event.postId, event.kind)
        is SearchEvent.OpenHashtag -> onOpenHashtag(event.name)
        is SearchEvent.OpenUrl, is SearchEvent.ShowError -> return false
    }
    return true
}
