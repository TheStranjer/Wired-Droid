package zone.thewired.droid.feature.timeline

import zone.thewired.droid.core.model.EngagementKind

/** Where a timeline can send the reader; the app shell decides what each destination is. */
public data class TimelineNavigation(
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
    /** Opens the scrobble form, to post what is playing. */
    val onScrobble: () -> Unit,
)

/** Carries out [event] when it is about going somewhere, and says whether it was. */
internal fun TimelineNavigation.handle(event: TimelineEvent): Boolean {
    when (event) {
        is TimelineEvent.OpenThread -> onOpenThread(event.postId)
        is TimelineEvent.OpenProfile -> onOpenProfile(event.accountId)
        is TimelineEvent.OpenMedia -> onOpenMedia(event.postId, event.index)
        is TimelineEvent.Reply -> onCompose(event.postId)
        is TimelineEvent.Quote -> onQuote(event.postId)
        is TimelineEvent.OpenEngagement -> onOpenEngagement(event.postId, event.kind)
        is TimelineEvent.OpenHashtag -> onOpenHashtag(event.name)
        is TimelineEvent.OpenUrl, is TimelineEvent.ShowError -> return false
    }
    return true
}
