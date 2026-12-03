package zone.thewired.droid.feature.profile

import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.ui.post.PostAction
import zone.thewired.droid.core.ui.richtext.RichLink

/**
 * The event that answers this action on [post] by moving somewhere else, or null when the action
 * changes the post instead (toggles and votes).
 */
internal fun PostAction.toNavigationEvent(post: Post): ProfileEvent? =
    when (this) {
        PostAction.OpenThread -> ProfileEvent.OpenThread(postId = post.id)

        is PostAction.OpenQuoted -> ProfileEvent.OpenThread(postId = postId)

        is PostAction.OpenAuthor -> ProfileEvent.OpenProfile(accountId = author.id)

        PostAction.Reply -> ProfileEvent.Reply(postId = post.id)

        PostAction.Quote -> ProfileEvent.Quote(postId = post.id)

        is PostAction.OpenEngagement -> ProfileEvent.OpenEngagement(postId = post.id, kind = kind)

        is PostAction.OpenMedia -> ProfileEvent.OpenMedia(postId = post.id, index = index)

        is PostAction.OpenLink -> link.toEvent()

        PostAction.ToggleBoost,
        PostAction.ToggleFavourite,
        PostAction.ToggleBookmark,
        is PostAction.ToggleReaction,
        is PostAction.Vote,
        -> null
    }

/** Hashtags open their timeline; mentions and web links open in the browser until profiles can be resolved. */
internal fun RichLink.toEvent(): ProfileEvent =
    when (this) {
        is RichLink.Hashtag -> ProfileEvent.OpenHashtag(name = name)
        is RichLink.Url -> ProfileEvent.OpenUrl(url = url)
        is RichLink.Mention -> ProfileEvent.OpenUrl(url = url)
    }
