package zone.thewired.droid.feature.compose

import zone.thewired.droid.core.datastore.StoredDraft
import zone.thewired.droid.core.datastore.StoredDraftMedia
import zone.thewired.droid.core.datastore.StoredDraftPoll
import kotlin.time.Instant

/** The context a draft is kept under: a reply to [replyToId], a quote of [quoteId], or a new post. */
internal fun draftContext(
    replyToId: String?,
    quoteId: String?,
): String =
    when {
        replyToId != null -> "reply:$replyToId"
        quoteId != null -> "quote:$quoteId"
        else -> "new"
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
        scheduledAt = null,
        language = null,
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
 * switch, the sensitive flag, Markdown when the server offers it, and the poll. Text, files and recipients
 * are put back elsewhere.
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
    )

/** This reply addressed again to those of [handles] that are still among its recipients. */
internal fun ComposeUiState.readdressing(handles: List<String>): ComposeUiState =
    copy(addressed = replyRecipients.filter { it.toString() in handles })
