package zone.thewired.droid.feature.search

import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.ui.post.PostAction
import zone.thewired.droid.core.ui.richtext.RichLink

/**
 * The event that answers this action on [post] by moving somewhere else, or null when the action
 * changes the post instead (toggles and votes).
 */
internal fun PostAction.toNavigationEvent(post: Post): SearchEvent? =
    when (this) {
        PostAction.OpenThread -> SearchEvent.OpenThread(postId = post.id)

        is PostAction.OpenQuoted -> SearchEvent.OpenThread(postId = postId)

        is PostAction.OpenAuthor -> SearchEvent.OpenProfile(accountId = author.id)

        PostAction.Reply -> SearchEvent.Reply(postId = post.id)

        PostAction.Quote -> SearchEvent.Quote(postId = post.id)

        is PostAction.OpenEngagement -> SearchEvent.OpenEngagement(postId = post.id, kind = kind)

        is PostAction.OpenMedia -> SearchEvent.OpenMedia(postId = post.id, index = index)

        is PostAction.OpenLink -> link.toEvent()

        PostAction.ToggleBoost,
        PostAction.ToggleFavourite,
        PostAction.ToggleBookmark,
        is PostAction.ToggleReaction,
        is PostAction.Vote,
        -> null
    }

/** Hashtags open their timeline; mentions and web links open in the browser until profiles can be resolved. */
private fun RichLink.toEvent(): SearchEvent =
    when (this) {
        is RichLink.Hashtag -> SearchEvent.OpenHashtag(name = name)
        is RichLink.Url -> SearchEvent.OpenUrl(url = url)
        is RichLink.Mention -> SearchEvent.OpenUrl(url = url)
    }
