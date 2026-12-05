package zone.thewired.droid.feature.compose

import zone.thewired.droid.core.model.Handle
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.model.Visibility
import zone.thewired.droid.core.protocol.ServerLimits
import zone.thewired.droid.core.protocol.session.SessionError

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
    /** The handle of the account that writes, shown in the header, or null until it is known. */
    val accountHandle: String? = null,
    /** The visibilities the reader may pick from. */
    val availableVisibilities: List<Visibility> = Visibility.entries - Visibility.LocalOnly,
    /** Whether send was pressed and the post waits for its files or is on its way to the server. */
    val isSending: Boolean = false,
    /** Why the last send failed, or null; shown with `[retry]` until the reader sends again or dismisses it. */
    val sendFailure: SessionError? = null,
    /** Whether the post being replied to is still loading. */
    val isLoadingReply: Boolean = false,
    /** Whether the draft answers a post, whether or not that post has loaded; a reply never reads "new post". */
    val isReply: Boolean = false,
    /** Why the post being answered could not be loaded, or null; while set, the reader must retry or continue. */
    val replyFailure: SessionError? = null,
    /** Whether the reply goes out without its target's visibility checked; a warning line says so. */
    val isReplyUnchecked: Boolean = false,
    /** Whether the dialog that asks who may see the unchecked reply is open. */
    val isReplyVisibilityAsked: Boolean = false,
    /** The post being quoted, or null for a post that quotes none or while it loads. */
    val quoteOf: Post? = null,
    /** Whether the post being quoted is still loading. */
    val isLoadingQuote: Boolean = false,
    /** The server's limits on media and polls; [maxCharacters] is the one for text. */
    val limits: ServerLimits = ServerLimits.DEFAULT,
    /** The files attached to the post, in the order they are shown and sent. */
    val attachments: List<AttachmentState> = emptyList(),
    /** How many files of a restored draft the server no longer had, so they were dropped; 0 hides the note. */
    val expiredMediaCount: Int = 0,
    /** Whether the media is hidden until the reader asks. */
    val isSensitive: Boolean = false,
    /** The poll being written, or null when the post has none; a post holds a poll or media, never both. */
    val poll: PollEditorState? = null,
    /** The accounts a reply is addressed to outside its text, listed above it; empty when the text names them. */
    val addressed: List<Handle> = emptyList(),
    /** Every account a reply addressed outside its text may go to, in order; [addressed] is the ticked part of it. */
    val replyRecipients: List<Handle> = emptyList(),
    /** Whether the account's server formats posts written in Markdown, so the switch is offered. */
    val isMarkdownAvailable: Boolean = false,
    /** Whether the text is Markdown; on by default, and sent as such only where [isMarkdownAvailable]. */
    val isMarkdown: Boolean = true,
    /** The post being edited, or null for a new post or while it loads. */
    val editing: Post? = null,
    /** Whether the post being edited is still loading. */
    val isLoadingEdit: Boolean = false,
    /** Whether the post to edit could not be loaded; nothing can be sent, as it would go out as a new post. */
    val isEditFailed: Boolean = false,
)

/** How many more characters the post may hold: the limit minus the text and the shown warning, in code points. */
public val ComposeUiState.remaining: Int
    get() = maxCharacters - (text.codePointLength() + if (isSpoilerShown) spoilerText.codePointLength() else 0)

/**
 * Whether the post may be sent now: it has text (or media), fits the limit, is not already being sent,
 * the post being answered, the quoted post and the edited post are known, every file is uploaded or being
 * processed by the server (the send waits for it) and every poll option has text.
 */
public fun ComposeUiState.canSend(): Boolean =
    hasContent() &&
        remaining >= 0 &&
        !isSending &&
        areTargetsKnown() &&
        attachments.all { it.status.isOnServer } &&
        poll?.isComplete() != false

/** Whether every post this draft builds on is here: the one answered, the one quoted and the one edited. */
private fun ComposeUiState.areTargetsKnown(): Boolean =
    !isLoadingReply && replyFailure == null && !isLoadingQuote && !isLoadingEdit && !isEditFailed

/** Whether there is something to say: text, or at least one file, which needs no text. */
private fun ComposeUiState.hasContent(): Boolean = text.isNotBlank() || attachments.isNotEmpty()

/** The number of code points in this text, so an emoji counts once however many chars it takes. */
private fun String.codePointLength(): Int = codePointCount(beginIndex = 0, endIndex = length)
