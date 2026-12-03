package zone.thewired.droid.feature.search

import zone.thewired.droid.core.logging.LogLevel
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.protocol.session.ProfileLinkTarget
import zone.thewired.droid.core.protocol.session.SearchApi
import zone.thewired.droid.core.protocol.session.profileLinkTarget
import zone.thewired.droid.core.ui.post.PostAction
import zone.thewired.droid.core.ui.richtext.RichLink

/** The tag the link steps are logged under. */
private const val LINK_LOG_TAG = "SearchLinks"

/**
 * The event that answers this action on [post] by moving somewhere else, or null when the action
 * changes the post instead (toggles and votes). Link taps are null too: they are answered by
 * `RichLink.toEvent`, because a mention may need the server.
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

        is PostAction.OpenLink -> null

        PostAction.ToggleBoost,
        PostAction.ToggleFavourite,
        PostAction.ToggleBookmark,
        is PostAction.ToggleReaction,
        is PostAction.Vote,
        -> null
    }

/**
 * The event that answers a tap on this link: a hashtag opens its timeline, a web link opens outside the app,
 * and a mention opens the profile [search] resolves it to, or its web page when the server knows no such
 * account. Each mention step is noted in [log].
 */
internal suspend fun RichLink.toEvent(
    search: SearchApi?,
    log: LogSink,
): SearchEvent =
    when (this) {
        is RichLink.Hashtag -> {
            SearchEvent.OpenHashtag(name = name)
        }

        is RichLink.Url -> {
            SearchEvent.OpenUrl(url = url)
        }

        is RichLink.Mention -> {
            log.log(level = LogLevel.Debug, tag = LINK_LOG_TAG, message = "mention tapped, resolving")
            val target = search.profileLinkTarget(url)
            log.log(level = LogLevel.Debug, tag = LINK_LOG_TAG, message = "mention resolved: $target")
            target.toEvent()
        }
    }

/** The event that answers a tap on a profile link that led to [this]. */
private fun ProfileLinkTarget.toEvent(): SearchEvent =
    when (this) {
        is ProfileLinkTarget.Account -> SearchEvent.OpenProfile(accountId = accountId)
        is ProfileLinkTarget.Web -> SearchEvent.OpenUrl(url = url)
        is ProfileLinkTarget.Failed -> SearchEvent.ShowError(error = error)
    }
