package zone.thewired.droid.feature.notifications

import zone.thewired.droid.core.model.EngagementKind
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.ui.post.PostAction
import zone.thewired.droid.core.ui.richtext.RichLink

/** Where the notifications can send the reader; the app shell decides what each destination is. */
public data class NotificationsNavigation(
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
internal fun NotificationsNavigation.handle(event: NotificationsEvent): Boolean {
    when (event) {
        is NotificationsEvent.OpenThread -> onOpenThread(event.postId)
        is NotificationsEvent.OpenProfile -> onOpenProfile(event.accountId)
        is NotificationsEvent.OpenMedia -> onOpenMedia(event.postId, event.index)
        is NotificationsEvent.Reply -> onReply(event.postId)
        is NotificationsEvent.Quote -> onQuote(event.postId)
        is NotificationsEvent.OpenEngagement -> onOpenEngagement(event.postId, event.kind)
        is NotificationsEvent.OpenHashtag -> onOpenHashtag(event.name)
        is NotificationsEvent.OpenUrl, is NotificationsEvent.ShowError -> return false
    }
    return true
}

/**
 * The event that answers this action on [post] by moving somewhere else, or null when the action
 * changes the post instead (toggles and votes).
 */
internal fun PostAction.toNavigationEvent(post: Post): NotificationsEvent? =
    when (this) {
        PostAction.OpenThread -> NotificationsEvent.OpenThread(postId = post.id)

        is PostAction.OpenQuoted -> NotificationsEvent.OpenThread(postId = postId)

        is PostAction.OpenAuthor -> NotificationsEvent.OpenProfile(accountId = author.id)

        PostAction.Reply -> NotificationsEvent.Reply(postId = post.id)

        PostAction.Quote -> NotificationsEvent.Quote(postId = post.id)

        is PostAction.OpenEngagement -> NotificationsEvent.OpenEngagement(postId = post.id, kind = kind)

        is PostAction.OpenMedia -> NotificationsEvent.OpenMedia(postId = post.id, index = index)

        is PostAction.OpenLink -> link.toEvent()

        PostAction.ToggleBoost,
        PostAction.ToggleFavourite,
        PostAction.ToggleBookmark,
        is PostAction.ToggleReaction,
        is PostAction.Vote,
        -> null
    }

/** Hashtags open their timeline; mentions and web links open in the browser until profiles can be resolved. */
private fun RichLink.toEvent(): NotificationsEvent =
    when (this) {
        is RichLink.Hashtag -> NotificationsEvent.OpenHashtag(name = name)
        is RichLink.Url -> NotificationsEvent.OpenUrl(url = url)
        is RichLink.Mention -> NotificationsEvent.OpenUrl(url = url)
    }
