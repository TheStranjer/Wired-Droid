package zone.thewired.droid.feature.compose

import zone.thewired.droid.core.protocol.session.PostDraft

/**
 * This state as the draft the server takes, a reply to [replyToId] when it is set: the warning only while
 * it is shown, the ids of the uploaded files in order, the poll, the id of the quoted post, whether the
 * text is Markdown where the server formats it, and its language. [idempotencyKey] stays the same across
 * retries of one draft.
 */
internal fun ComposeUiState.toPostDraft(
    replyToId: String?,
    idempotencyKey: String,
): PostDraft =
    PostDraft(
        text = text,
        visibility = visibility,
        spoilerText = if (isSpoilerShown) spoilerText else "",
        isSensitive = isSensitive,
        mediaIds = attachments.mapNotNull { (it.status as? AttachmentStatus.Uploaded)?.mediaId },
        poll = poll?.toDraft(),
        replyToId = replyToId,
        quoteId = quoteOf?.id,
        addressed = addressed,
        isMarkdown = isMarkdown && isMarkdownAvailable,
        idempotencyKey = idempotencyKey,
        language = language,
    )
