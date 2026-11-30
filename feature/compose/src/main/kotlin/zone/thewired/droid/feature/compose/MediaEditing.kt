package zone.thewired.droid.feature.compose

/** How many more files the draft takes: none beside a poll, otherwise what the server allows minus what is attached. */
internal val ComposeUiState.mediaSlots: Int
    get() = if (poll != null) 0 else (limits.maxMediaAttachments - attachments.size).coerceAtLeast(0)

/** Whether a poll may be added: the post has no media and no poll yet. */
internal val ComposeUiState.isPollAllowed: Boolean
    get() = poll == null && attachments.isEmpty()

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

/** This state with the description of the attachment [localId] set to [text], unless the file is uploaded. */
internal fun ComposeUiState.withDescription(
    localId: String,
    text: String,
): ComposeUiState =
    withAttachment(localId) { if (it.status is AttachmentStatus.Uploaded) it else it.copy(description = text) }

/** This state with the sensitive flag flipped, which only matters while there is media. */
internal fun ComposeUiState.withSensitiveToggled(): ComposeUiState =
    if (attachments.isEmpty()) this else copy(isSensitive = !isSensitive)
