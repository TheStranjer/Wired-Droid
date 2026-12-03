package zone.thewired.droid.feature.profile

import zone.thewired.droid.core.logging.LogLevel
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.protocol.session.ProfileLinkTarget
import zone.thewired.droid.core.protocol.session.SearchApi
import zone.thewired.droid.core.protocol.session.profileLinkTarget
import zone.thewired.droid.core.ui.post.PostAction
import zone.thewired.droid.core.ui.richtext.RichLink

/** The tag the link steps are logged under. */
private const val LINK_LOG_TAG = "ProfileLinks"

/**
 * The event that answers this action on [post] by moving somewhere else, or null when the action
 * changes the post instead (toggles and votes). Link taps are null too: they are answered by
 * `RichLink.toEvent`, because a mention may need the server.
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
): ProfileEvent =
    when (this) {
        is RichLink.Hashtag -> {
            ProfileEvent.OpenHashtag(name = name)
        }

        is RichLink.Url -> {
            ProfileEvent.OpenUrl(url = url)
        }

        is RichLink.Mention -> {
            log.log(level = LogLevel.Debug, tag = LINK_LOG_TAG, message = "mention tapped, resolving")
            val target = search.profileLinkTarget(url)
            log.log(level = LogLevel.Debug, tag = LINK_LOG_TAG, message = "mention resolved: $target")
            target.toEvent()
        }
    }

/** The event that answers a tap on a profile link that led to [this]. */
private fun ProfileLinkTarget.toEvent(): ProfileEvent =
    when (this) {
        is ProfileLinkTarget.Account -> ProfileEvent.OpenProfile(accountId = accountId)
        is ProfileLinkTarget.Web -> ProfileEvent.OpenUrl(url = url)
        is ProfileLinkTarget.Failed -> ProfileEvent.ShowError(error = error)
    }
