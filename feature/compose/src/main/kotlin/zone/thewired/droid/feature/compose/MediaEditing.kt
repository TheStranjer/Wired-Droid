package zone.thewired.droid.feature.compose

/** How many more files the draft takes: none beside a poll, otherwise what the server allows minus what is attached. */
internal val ComposeUiState.mediaSlots: Int
    get() = if (poll != null) 0 else (limits.maxMediaAttachments - attachments.size).coerceAtLeast(0)

/** Whether a poll may be added: the post has no media and no poll yet. */
internal val ComposeUiState.isPollAllowed: Boolean
    get() = poll == null && attachments.isEmpty()

/** Whether the server has the file, and with it the description that was sent along. */
internal val AttachmentStatus.isOnServer: Boolean
    get() = this is AttachmentStatus.Uploaded || this is AttachmentStatus.Processing

/** Whether a file of the draft is still being processed by the server. */
internal val ComposeUiState.isProcessingMedia: Boolean
    get() = attachments.any { it.status is AttachmentStatus.Processing }

/** Whether a send has to wait: a file is still uploading (added after send was pressed) or being processed. */
internal val ComposeUiState.isAwaitingMedia: Boolean
    get() = isProcessingMedia || attachments.any { it.status is AttachmentStatus.Uploading }

/** This state with [added] attached after the others. */
internal fun ComposeUiState.withAttachments(added: List<AttachmentState>): ComposeUiState =
    copy(attachments = attachments + added)

/** This state without the attachment [localId]; the sensitive flag goes with the last file. */
internal fun ComposeUiState.withoutAttachment(localId: String): ComposeUiState {
    val rest = attachments.filterNot { it.localId == localId }
    return copy(attachments = rest, isSensitive = isSensitive && rest.isNotEmpty())
}

/** This state with [change] applied to the attachment [localId]; without it this state stays as it is. */
internal fun ComposeUiState.withAttachment(
    localId: String,
    change: (AttachmentState) -> AttachmentState,
): ComposeUiState = copy(attachments = attachments.map { if (it.localId == localId) change(it) else it })

/** This state with the description of the attachment [localId] set to [text], unless the server has the file. */
internal fun ComposeUiState.withDescription(
    localId: String,
    text: String,
): ComposeUiState = withAttachment(localId) { if (it.status.isOnServer) it else it.copy(description = text) }

/** This state with the sensitive flag flipped, which only matters while there is media. */
internal fun ComposeUiState.withSensitiveToggled(): ComposeUiState =
    if (attachments.isEmpty()) this else copy(isSensitive = !isSensitive)
