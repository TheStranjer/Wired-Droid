package zone.thewired.droid.feature.compose

import zone.thewired.droid.core.model.Handle
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.model.Visibility
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.has

/** The visibilities from least to most restricted, so a reply can never be more public than its target. */
private val RESTRICTION_ORDER =
    listOf(
        Visibility.Public,
        Visibility.Unlisted,
        Visibility.LocalOnly,
        Visibility.FollowersOnly,
        Visibility.Direct,
    )

/** The visibilities a server with these capabilities lets a post have: all, but local-only only where supported. */
internal fun Capabilities.postVisibilities(): List<Visibility> =
    Visibility.entries.filter { it != Visibility.LocalOnly || has(Capability.LocalOnlyPosts) }

/**
 * This state as a reply to [target]: the target is kept, the text starts with the handles to answer
 * (unless the reader already typed), the visibility is the more restricted of the current one and the
 * target's, and the target's content warning is copied and shown. [own] is left out of the handles.
 */
internal fun ComposeUiState.replyingTo(
    target: Post,
    own: Handle?,
): ComposeUiState {
    val restricted =
        maxOf(
            a = visibility,
            b = target.visibility,
            comparator = compareBy<Visibility> { RESTRICTION_ORDER.indexOf(it) },
        )
    val hasWarning = target.spoilerText.isNotBlank()
    return copy(
        replyTo = target,
        text = text.ifEmpty { target.replyHandles(own) },
        visibility = if (restricted in availableVisibilities) restricted else Visibility.FollowersOnly,
        spoilerText = if (hasWarning) target.spoilerText else spoilerText,
        isSpoilerShown = isSpoilerShown || hasWarning,
        isLoadingReply = false,
    )
}

/** The author and every mentioned account but [own], each as `@user@host ` and without repeats. */
private fun Post.replyHandles(own: Handle?): String =
    (listOf(author.handle) + mentions)
        .asSequence()
        .distinctBy { it.key() }
        .filterNot { it.key() == own?.key() }
        .joinToString(separator = "") { "$it " }

/** The handle in a form that compares equal however the server cased it. */
private fun Handle.key(): String = toString().lowercase()
