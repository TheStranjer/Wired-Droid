package zone.thewired.droid.core.ui.post

import zone.thewired.droid.core.logging.LogLevel
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.protocol.session.ProfileLinkTarget
import zone.thewired.droid.core.protocol.session.SearchApi
import zone.thewired.droid.core.protocol.session.profileLinkTarget
import zone.thewired.droid.core.ui.richtext.RichLink

/** The tag the link steps are logged under. */
private const val LINK_LOG_TAG = "PostLinks"

/**
 * The event that answers this action on [post] by moving somewhere else, or null when the action
 * changes the post instead (toggles and votes). Link taps are null too: they are answered by
 * `RichLink.toNavigationEvent`, because a mention may need the server.
 */
public fun PostAction.toNavigationEvent(post: Post): PostNavigationEvent? =
    when (this) {
        PostAction.OpenThread -> PostNavigationEvent.OpenThread(postId = post.id)

        is PostAction.OpenQuoted -> PostNavigationEvent.OpenThread(postId = postId)

        is PostAction.OpenAuthor -> PostNavigationEvent.OpenProfile(accountId = author.id)

        PostAction.Reply -> PostNavigationEvent.Reply(postId = post.id)

        PostAction.Quote -> PostNavigationEvent.Quote(postId = post.id)

        PostAction.Edit -> PostNavigationEvent.Edit(postId = post.id)

        is PostAction.OpenEngagement -> PostNavigationEvent.OpenEngagement(postId = post.id, kind = kind)

        is PostAction.OpenMedia -> PostNavigationEvent.OpenMedia(postId = post.id, index = index)

        is PostAction.OpenLink,
        PostAction.ToggleBoost,
        PostAction.ToggleFavourite,
        PostAction.ToggleBookmark,
        is PostAction.ToggleReaction,
        is PostAction.Vote,
        is PostMenuAction,
        is PostAction.SaveMedia,
        is PostAction.ShareMedia,
        -> toMediaFileEvent(post)
    }

/**
 * The event that saves or shares one of [post]'s attachments, or null when this action asks for neither or its
 * position holds no attachment.
 */
private fun PostAction.toMediaFileEvent(post: Post): PostNavigationEvent? =
    if (this is PostAction.SaveMedia) {
        post.media.getOrNull(index)?.let { PostNavigationEvent.SaveMedia(media = it) }
    } else {
        (this as? PostAction.ShareMedia)
            ?.let { post.media.getOrNull(it.index) }
            ?.let { PostNavigationEvent.ShareMedia(media = it) }
    }

/**
 * The event that answers a tap on this link: a hashtag opens its timeline, a web link opens outside the app,
 * and a mention opens the profile [search] resolves it to, or its web page when the server knows no such
 * account. Each mention step is noted in [log].
 */
public suspend fun RichLink.toNavigationEvent(
    search: SearchApi?,
    log: LogSink,
): PostNavigationEvent =
    when (this) {
        is RichLink.Hashtag -> {
            PostNavigationEvent.OpenHashtag(name = name)
        }

        is RichLink.Url -> {
            PostNavigationEvent.OpenUrl(url = url)
        }

        is RichLink.Mention -> {
            log.log(level = LogLevel.Debug, tag = LINK_LOG_TAG, message = "mention tapped, resolving")
            val target = search.profileLinkTarget(url)
            log.log(level = LogLevel.Debug, tag = LINK_LOG_TAG, message = "mention resolved: $target")
            target.toNavigationEvent()
        }
    }

/** The event that answers a tap on a profile link that led to [this]. */
private fun ProfileLinkTarget.toNavigationEvent(): PostNavigationEvent =
    when (this) {
        is ProfileLinkTarget.Account -> PostNavigationEvent.OpenProfile(accountId = accountId)
        is ProfileLinkTarget.Web -> PostNavigationEvent.OpenUrl(url = url)
        is ProfileLinkTarget.Failed -> PostNavigationEvent.ShowError(error = error)
    }
