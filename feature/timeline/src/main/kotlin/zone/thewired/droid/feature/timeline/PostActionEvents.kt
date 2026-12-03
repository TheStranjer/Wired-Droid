package zone.thewired.droid.feature.timeline

import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.ui.post.PostAction
import zone.thewired.droid.core.ui.richtext.RichLink

/**
 * The event that answers this action on [post] by moving somewhere else, or null when the action
 * changes the post instead (toggles and votes).
 */
internal fun PostAction.toNavigationEvent(post: Post): TimelineEvent? =
    when (this) {
        PostAction.OpenThread -> TimelineEvent.OpenThread(postId = post.id)

        is PostAction.OpenQuoted -> TimelineEvent.OpenThread(postId = postId)

        is PostAction.OpenAuthor -> TimelineEvent.OpenProfile(accountId = author.id)

        PostAction.Reply -> TimelineEvent.Reply(postId = post.id)

        PostAction.Quote -> TimelineEvent.Quote(postId = post.id)

        is PostAction.OpenEngagement -> TimelineEvent.OpenEngagement(postId = post.id, kind = kind)

        is PostAction.OpenMedia -> TimelineEvent.OpenMedia(postId = post.id, index = index)

        is PostAction.OpenLink -> link.toEvent()

        PostAction.ToggleBoost,
        PostAction.ToggleFavourite,
        PostAction.ToggleBookmark,
        is PostAction.ToggleReaction,
        is PostAction.Vote,
        -> null
    }

/** Hashtags open their timeline; mentions and web links open in the browser until profiles can be resolved. */
private fun RichLink.toEvent(): TimelineEvent =
    when (this) {
        is RichLink.Hashtag -> TimelineEvent.OpenHashtag(name = name)
        is RichLink.Url -> TimelineEvent.OpenUrl(url = url)
        is RichLink.Mention -> TimelineEvent.OpenUrl(url = url)
    }
