package zone.thewired.droid.feature.compose

/** Why a draft cannot be sent yet. */
internal enum class SendBlocker {
    /** There is no text and no file. */
    Empty,

    /** The text is longer than the server allows. */
    TooLong,

    /** The post being answered or quoted is still loading. */
    Loading,

    /** The post being answered could not be loaded; its banner says so. */
    ReplyFailed,

    /** A file failed to upload. */
    FailedFile,

    /** A file is still uploading. */
    Uploading,

    /** A poll option is empty. */
    IncompletePoll,

    /** The post being edited is still loading. */
    LoadingEdit,

    /** The post to edit could not be loaded, so what is written would go out as a new post. */
    EditFailed,
}

/** What stops this draft from being sent, ignoring a send under way, or null when nothing does. */
internal fun ComposeUiState.sendBlocker(): SendBlocker? = draftBlocker() ?: editBlocker()

/** What about the edited post stops the send, or null for a new post or an edit that has loaded. */
private fun ComposeUiState.editBlocker(): SendBlocker? =
    when {
        isLoadingEdit -> SendBlocker.LoadingEdit
        isEditFailed -> SendBlocker.EditFailed
        else -> null
    }

/** What about the draft itself, and the posts it answers or quotes, stops the send, or null. */
private fun ComposeUiState.draftBlocker(): SendBlocker? =
    when {
        !hasContent() -> SendBlocker.Empty
        remaining < 0 -> SendBlocker.TooLong
        isLoadingReply || isLoadingQuote -> SendBlocker.Loading
        replyFailure != null -> SendBlocker.ReplyFailed
        attachments.any { it.status is AttachmentStatus.Failed } -> SendBlocker.FailedFile
        attachments.any { it.status is AttachmentStatus.Uploading } -> SendBlocker.Uploading
        poll?.isComplete() == false -> SendBlocker.IncompletePoll
        else -> null
    }

/** The line that tells the reader why the post cannot be sent, or null when it needs no words. */
internal fun SendBlocker.reason(): Int? =
    when (this) {
        SendBlocker.Empty, SendBlocker.ReplyFailed -> null
        SendBlocker.TooLong -> R.string.compose_blocked_too_long
        SendBlocker.Loading -> R.string.compose_blocked_loading
        SendBlocker.FailedFile -> R.string.compose_blocked_failed_file
        SendBlocker.Uploading -> R.string.compose_blocked_uploading
        SendBlocker.IncompletePoll -> R.string.compose_blocked_poll
        SendBlocker.LoadingEdit -> R.string.compose_blocked_loading_edit
        SendBlocker.EditFailed -> R.string.compose_blocked_edit_failed
    }
