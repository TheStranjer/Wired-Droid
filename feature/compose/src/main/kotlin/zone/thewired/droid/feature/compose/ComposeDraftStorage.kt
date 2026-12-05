package zone.thewired.droid.feature.compose

import zone.thewired.droid.core.datastore.StoredDraft
import zone.thewired.droid.core.datastore.StoredDraftMedia
import zone.thewired.droid.core.datastore.StoredDraftPoll
import kotlin.time.Instant

/** The prefix of the context of a reply draft. */
private const val REPLY_PREFIX = "reply:"

/** The prefix of the context of a quote draft. */
private const val QUOTE_PREFIX = "quote:"

/** The context a draft is kept under: a reply to [replyToId], a quote of [quoteId], or a new post. */
internal fun draftContext(
    replyToId: String?,
    quoteId: String?,
): String =
    when {
        replyToId != null -> "$REPLY_PREFIX$replyToId"
        quoteId != null -> "$QUOTE_PREFIX$quoteId"
        else -> "new"
    }

/** What the draft kept under this context answers; anything unknown counts as a new post. */
internal fun String.toDraftTarget(): DraftTarget =
    when {
        startsWith(REPLY_PREFIX) -> DraftTarget(replyToId = removePrefix(REPLY_PREFIX), quoteId = null)
        startsWith(QUOTE_PREFIX) -> DraftTarget(replyToId = null, quoteId = removePrefix(QUOTE_PREFIX))
        else -> DraftTarget(replyToId = null, quoteId = null)
    }

/** Whether this draft holds anything beyond the [prefilled] text, so it is worth keeping. */
internal fun ComposeUiState.isWorthKeeping(prefilled: String): Boolean =
    text.trim() != prefilled.trim() || spoilerText.isNotBlank() || attachments.isNotEmpty() || poll != null

/** This draft as it is kept under [context], with its [idempotencyKey], saved at [savedAt]. */
internal fun ComposeUiState.toStoredDraft(
    context: String,
    idempotencyKey: String,
    savedAt: Instant,
): StoredDraft =
    StoredDraft(
        context = context,
        text = text,
        spoilerText = spoilerText,
        isSpoilerShown = isSpoilerShown,
        visibility = visibility,
        isSensitive = isSensitive,
        isMarkdown = isMarkdown,
        media = attachments.map { it.toStoredMedia() },
        poll =
            poll?.let { written ->
                StoredDraftPoll(
                    options = written.options,
                    durationSeconds = written.durationSeconds,
                    isMultipleChoice = written.isMultipleChoice,
                )
            },
        addressed = addressed.map { it.toString() },
        idempotencyKey = idempotencyKey,
        scheduledAt = scheduledAt,
        language = language,
        savedAt = savedAt,
    )

/** This file as it is kept with its draft. */
private fun AttachmentState.toStoredMedia(): StoredDraftMedia =
    StoredDraftMedia(
        uri = uri,
        mimeType = mimeType,
        description = description,
        mediaId = mediaId,
        sentDescription = sentDescription,
    )

/**
 * This state with the choices of [stored] put back: the visibility when the server offers it, the warning
 * switch, the sensitive flag, Markdown when the server offers it, the poll, the schedule and the language,
 * automatic included. Text, files and recipients are put back elsewhere.
 */
internal fun ComposeUiState.restoring(stored: StoredDraft): ComposeUiState =
    copy(
        visibility = if (stored.visibility in availableVisibilities) stored.visibility else visibility,
        isSpoilerShown = stored.isSpoilerShown,
        isSensitive = stored.isSensitive,
        isMarkdown = if (isMarkdownAvailable) stored.isMarkdown else isMarkdown,
        poll =
            stored.poll?.let { kept ->
                PollEditorState(
                    options = kept.options,
                    durationSeconds = kept.durationSeconds,
                    isMultipleChoice = kept.isMultipleChoice,
                )
            },
        scheduledAt = stored.scheduledAt,
        language = stored.language,
    )

/** This reply addressed again to those of [handles] that are still among its recipients. */
internal fun ComposeUiState.readdressing(handles: List<String>): ComposeUiState =
    copy(addressed = replyRecipients.filter { it.toString() in handles })
