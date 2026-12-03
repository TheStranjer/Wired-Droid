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
 * This state as a reply to [target]: the target is kept, the visibility is the more restricted of the
 * current one and the target's, and the target's content warning is copied and shown. The handles to answer
 * start the text (unless the reader already typed) only when the server cannot address outside the text;
 * when [isAddressedOutsideText] they go to `addressed` and the text is left alone. [own] is left out of them.
 */
internal fun ComposeUiState.replyingTo(
    target: Post,
    own: Handle?,
    isAddressedOutsideText: Boolean,
): ComposeUiState {
    val restricted =
        maxOf(
            a = visibility,
            b = target.visibility,
            comparator = compareBy<Visibility> { RESTRICTION_ORDER.indexOf(it) },
        )
    val hasWarning = target.spoilerText.isNotBlank()
    val handles = target.replyHandles(own)
    return copy(
        replyTo = target,
        text = if (isAddressedOutsideText) text else text.ifEmpty { handles.joinToString(separator = "") { "$it " } },
        addressed = if (isAddressedOutsideText) handles else emptyList(),
        replyRecipients = if (isAddressedOutsideText) handles else emptyList(),
        visibility = if (restricted in availableVisibilities) restricted else Visibility.FollowersOnly,
        spoilerText = if (hasWarning) target.spoilerText else spoilerText,
        isSpoilerShown = isSpoilerShown || hasWarning,
        isLoadingReply = false,
    )
}

/** The author and every mentioned account but [own], without repeats. */
private fun Post.replyHandles(own: Handle?): List<Handle> =
    (listOf(author.handle) + mentions)
        .asSequence()
        .distinctBy { it.key() }
        .filterNot { it.key() == own?.key() }
        .toList()

/** The handle in a form that compares equal however the server cased it. */
private fun Handle.key(): String = toString().lowercase()
