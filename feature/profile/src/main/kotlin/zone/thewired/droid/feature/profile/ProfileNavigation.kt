package zone.thewired.droid.feature.profile

import zone.thewired.droid.core.model.EngagementKind

/** Where a profile can send the reader; the app shell decides what each destination is. */
public data class ProfileNavigation(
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
    /** Opens the editor of the signed-in account's own profile. */
    val onEditProfile: () -> Unit,
)

/** Carries out [event] when it is about going somewhere, and says whether it was. */
internal fun ProfileNavigation.handle(event: ProfileEvent): Boolean {
    when (event) {
        is ProfileEvent.OpenThread -> onOpenThread(event.postId)
        is ProfileEvent.OpenProfile -> onOpenProfile(event.accountId)
        is ProfileEvent.OpenMedia -> onOpenMedia(event.postId, event.index)
        is ProfileEvent.Reply -> onCompose(event.postId)
        is ProfileEvent.Quote -> onQuote(event.postId)
        is ProfileEvent.OpenEngagement -> onOpenEngagement(event.postId, event.kind)
        is ProfileEvent.OpenHashtag -> onOpenHashtag(event.name)
        is ProfileEvent.EditProfile -> onEditProfile()
        is ProfileEvent.OpenUrl, is ProfileEvent.ShowError -> return false
    }
    return true
}
