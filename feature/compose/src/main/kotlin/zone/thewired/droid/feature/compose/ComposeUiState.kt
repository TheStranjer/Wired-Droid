package zone.thewired.droid.feature.compose

import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.model.Visibility
import zone.thewired.droid.core.protocol.ServerLimits

/** Everything the composer shows: the draft, who it replies to, the server's limits and whether it is being sent. */
public data class ComposeUiState(
    /** The text of the post. */
    val text: String = "",
    /** The content warning text; only sent while [isSpoilerShown]. */
    val spoilerText: String = "",
    /** Whether the content warning field is shown, and so whether the warning is part of the post. */
    val isSpoilerShown: Boolean = false,
    /** Who may see the post. */
    val visibility: Visibility = Visibility.Public,
    /** The post being replied to, or null for a new post or while it loads. */
    val replyTo: Post? = null,
    /** The most characters the server allows in a post. */
    val maxCharacters: Int = ServerLimits.DEFAULT.maxCharacters,
    /** The visibilities the reader may pick from. */
    val availableVisibilities: List<Visibility> = Visibility.entries - Visibility.LocalOnly,
    /** Whether the post is on its way to the server. */
    val isSending: Boolean = false,
    /** Whether the post being replied to is still loading. */
    val isLoadingReply: Boolean = false,
)

/** How many more characters the post may hold: the limit minus the text and the shown warning, in code points. */
public val ComposeUiState.remaining: Int
    get() = maxCharacters - (text.codePointLength() + if (isSpoilerShown) spoilerText.codePointLength() else 0)

/** Whether the post may be sent now: it has text, fits the limit and is not already being sent. */
public fun ComposeUiState.canSend(): Boolean = text.isNotBlank() && remaining >= 0 && !isSending

/** The number of code points in this text, so an emoji counts once however many chars it takes. */
private fun String.codePointLength(): Int = codePointCount(beginIndex = 0, endIndex = length)
