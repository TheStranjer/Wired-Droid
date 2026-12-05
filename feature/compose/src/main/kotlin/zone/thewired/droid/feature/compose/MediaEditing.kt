package zone.thewired.droid.feature.compose

/** How many more files the draft takes: none beside a poll, otherwise what the server allows minus what is attached. */
internal val ComposeUiState.mediaSlots: Int
    get() = if (poll != null) 0 else (limits.maxMediaAttachments - attachments.size).coerceAtLeast(0)

/** Whether a poll may be added: the server takes polls, the post has no media or poll yet, and is not an edit. */
internal val ComposeUiState.isPollAllowed: Boolean
    get() = isPollAvailable && poll == null && attachments.isEmpty() && !isEdit

/** Whether the server has the file, processed or not. */
internal val AttachmentStatus.isOnServer: Boolean
    get() = this is AttachmentStatus.Uploaded || this is AttachmentStatus.Processing

/** The id the server gave this file, or null while it is uploading or after it failed. */
internal val AttachmentState.mediaId: String?
    get() =
        when (val current = status) {
            is AttachmentStatus.Uploaded -> current.mediaId
            is AttachmentStatus.Processing -> current.mediaId
            AttachmentStatus.Uploading, is AttachmentStatus.Failed -> null
        }

/** Whether the server has this file but not its description as the reader wrote it. */
internal val AttachmentState.isDescriptionChanged: Boolean
    get() = mediaId != null && description != sentDescription

/**
 * Whether the post cannot go out with its files yet: one is not uploaded and processed, or its description
 * has changed since it was sent.
 */
internal val ComposeUiState.isMediaUnfinished: Boolean
    get() = attachments.any { it.status !is AttachmentStatus.Uploaded || it.isDescriptionChanged }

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

/** The attachment [localId], or null when the draft has none, such as after the reader removed it. */
internal fun ComposeUiState.findAttachment(localId: String): AttachmentState? =
    attachments.firstOrNull { it.localId == localId }

/** This state with the description of the attachment [localId] set to [text], however far its upload got. */
internal fun ComposeUiState.withDescription(
    localId: String,
    text: String,
): ComposeUiState = withAttachment(localId) { it.copy(description = text) }

/** This state with the sensitive flag flipped, which only matters while there is media. */
internal fun ComposeUiState.withSensitiveToggled(): ComposeUiState =
    if (attachments.isEmpty()) this else copy(isSensitive = !isSensitive)
