package zone.thewired.droid.core.protocol.session

import zone.thewired.droid.core.model.Handle
import zone.thewired.droid.core.model.Visibility

/**
 * A post the user is about to publish.
 */
public data class PostDraft(
    /** The text, as the user typed it. */
    val text: String,
    /** Who may see the post. */
    val visibility: Visibility,
    /** The content warning text; empty when there is none. */
    val spoilerText: String = "",
    /** Whether the media should be hidden until the reader asks. */
    val isSensitive: Boolean = false,
    /** The ids of media already uploaded with [PublishingApi.upload]. */
    val mediaIds: List<String> = emptyList(),
    /** The poll to attach, or null when there is none. */
    val poll: PollDraft? = null,
    /** The id of the post this one replies to, or null when it is not a reply. */
    val replyToId: String? = null,
    /** The id of the post this one quotes, or null when it quotes none. */
    val quoteId: String? = null,
    /**
     * The accounts a reply is addressed to without their handles in [text]; empty addresses only the handles
     * written in [text]. Sent only where the server has `Capability.ExplicitAddressing`.
     */
    val addressed: List<Handle> = emptyList(),
    /**
     * Whether [text] is Markdown for the server to format. Sent only where the server has
     * `Capability.MarkdownPosts`.
     */
    val isMarkdown: Boolean = false,
    /**
     * The key that makes the server create this post only once however often it is sent, or null for a new key
     * per request. The composer keeps one key per draft, so a retry after a lost answer cannot post twice.
     */
    val idempotencyKey: String? = null,
    /** The language of the text as an ISO 639 code, or null to let the server decide. */
    val language: String? = null,
)
