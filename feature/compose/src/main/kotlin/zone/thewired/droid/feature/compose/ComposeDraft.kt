package zone.thewired.droid.feature.compose

import zone.thewired.droid.core.protocol.session.PostDraft

/**
 * This state as the draft the server takes, a reply to [replyToId] when it is set: the warning only while
 * it is shown, the ids of the uploaded files in order, the poll and the id of the quoted post.
 */
internal fun ComposeUiState.toPostDraft(replyToId: String?): PostDraft =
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
    )
