package zone.thewired.droid.core.datastore

import zone.thewired.droid.core.model.Visibility
import kotlin.time.Instant

/** A post the reader started and left, kept on the device until it is sent or deleted. */
public data class StoredDraft(
    /** What the draft answers, as the composer names it (a new post, a reply or a quote); one draft per context. */
    val context: String,
    /** The text of the post. */
    val text: String,
    /** The content warning. */
    val spoilerText: String,
    /** Whether the content warning field is open. */
    val isSpoilerShown: Boolean,
    /** Who may see the post. */
    val visibility: Visibility,
    /** Whether the media is marked sensitive. */
    val isSensitive: Boolean,
    /** Whether the text is Markdown. */
    val isMarkdown: Boolean,
    /** The attached files. */
    val media: List<StoredDraftMedia>,
    /** The poll, or null. */
    val poll: StoredDraftPoll?,
    /** The handles the reply is addressed to. */
    val addressed: List<String>,
    /** The key that makes the server create the post once. */
    val idempotencyKey: String,
    /** When the post is to be published, or null for at once. */
    val scheduledAt: Instant?,
    /** The language of the post as an ISO 639 code, or null to let the server decide. */
    val language: String?,
    /** When the draft was last saved. */
    val savedAt: Instant,
)
