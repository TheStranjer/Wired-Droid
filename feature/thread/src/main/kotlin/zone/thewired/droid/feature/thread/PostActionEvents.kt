package zone.thewired.droid.feature.thread

import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.ui.post.PostAction
import zone.thewired.droid.core.ui.richtext.RichLink

/**
 * The event that answers this action on [post] by moving somewhere else, or null when the action
 * changes the post instead (toggles and votes).
 */
internal fun PostAction.toNavigationEvent(post: Post): ThreadEvent? =
    when (this) {
        PostAction.OpenThread -> ThreadEvent.OpenThread(postId = post.id)

        is PostAction.OpenQuoted -> ThreadEvent.OpenThread(postId = postId)

        is PostAction.OpenAuthor -> ThreadEvent.OpenProfile(accountId = author.id)

        PostAction.Reply -> ThreadEvent.Reply(postId = post.id)

        PostAction.Quote -> ThreadEvent.Quote(postId = post.id)

        is PostAction.OpenEngagement -> ThreadEvent.OpenEngagement(postId = post.id, kind = kind)

        is PostAction.OpenMedia -> ThreadEvent.OpenMedia(postId = post.id, index = index)

        is PostAction.OpenLink -> link.toEvent()

        PostAction.ToggleBoost,
        PostAction.ToggleFavourite,
        PostAction.ToggleBookmark,
        is PostAction.ToggleReaction,
        is PostAction.Vote,
        -> null
    }

/** Hashtags open their timeline; mentions and web links open in the browser until profiles can be resolved. */
private fun RichLink.toEvent(): ThreadEvent =
    when (this) {
        is RichLink.Hashtag -> ThreadEvent.OpenHashtag(name = name)
        is RichLink.Url -> ThreadEvent.OpenUrl(url = url)
        is RichLink.Mention -> ThreadEvent.OpenUrl(url = url)
    }
