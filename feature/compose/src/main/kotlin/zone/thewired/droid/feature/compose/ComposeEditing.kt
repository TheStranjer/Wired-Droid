package zone.thewired.droid.feature.compose

import kotlinx.coroutines.flow.update
import zone.thewired.droid.core.data.interactions.replace
import zone.thewired.droid.core.model.MediaAttachment
import zone.thewired.droid.core.model.MediaType
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.protocol.session.AccountSession
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.PostEdit
import zone.thewired.droid.core.protocol.session.PostSource
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.protocol.session.map

/** Starts the local id of a file the edited post already has, apart from those of newly picked files. */
private const val ATTACHED_PREFIX = "attached:"

/** Whether the composer edits a post, whether or not that post has loaded; an edit never reads "new post". */
internal val ComposeUiState.isEdit: Boolean
    get() = editing != null || isLoadingEdit || isEditFailed

/** This draft, filled from [post] and its [source] for editing: text, warning, sensitivity and media. */
internal fun ComposeUiState.editingFrom(
    post: Post,
    source: PostSource,
): ComposeUiState =
    copy(
        editing = post,
        isLoadingEdit = false,
        text = source.text,
        spoilerText = source.spoilerText,
        isSpoilerShown = source.spoilerText.isNotEmpty(),
        visibility = post.visibility,
        availableVisibilities = listOf(post.visibility),
        isSensitive = post.isSensitive,
        attachments = post.media.map { it.toAttachment() },
    )

/** The attachment this already-attached file shows as: uploaded, its description as the server has it. */
internal fun MediaAttachment.toAttachment(): AttachmentState =
    AttachmentState(
        localId = "$ATTACHED_PREFIX$id",
        uri = previewUrl ?: url,
        mimeType = type.mimeType(),
        description = description.orEmpty(),
        status = AttachmentStatus.Uploaded(mediaId = id),
        sentDescription = description.orEmpty(),
    )

/** The broad MIME type of this kind of file; it is for the preview only, as the file is never sent again. */
internal fun MediaType.mimeType(): String =
    when (this) {
        MediaType.Image, MediaType.Unknown -> "image/*"
        MediaType.Video, MediaType.Gifv -> "video/*"
        MediaType.Audio -> "audio/*"
    }

/** The edit this draft sends: changed descriptions travel with it, by media id. */
internal fun ComposeUiState.toPostEdit(): PostEdit =
    PostEdit(
        text = text,
        spoilerText = if (isSpoilerShown) spoilerText else "",
        isSensitive = isSensitive && attachments.isNotEmpty(),
        mediaIds = attachments.mapNotNull { (it.status as? AttachmentStatus.Uploaded)?.mediaId },
        mediaDescriptions = attachments.mapNotNull { it.changedDescription() }.toMap(),
        isMarkdown = isMarkdown && isMarkdownAvailable,
    )

/** This file's media id and description when the server has another description for it, otherwise null. */
private fun AttachmentState.changedDescription(): Pair<String, String>? =
    mediaId?.takeIf { isDescriptionChanged }?.let { it to description }

/**
 * Loads the post [postId] and its source, and fills the draft with them. After a failure the draft stays
 * empty and cannot be sent, so an edit never goes out as a new post.
 */
internal suspend fun ComposeViewModel.loadEdit(postId: String) {
    debug("edited post requested")
    val outcome =
        when (val post = fetchPost(postId)) {
            is Outcome.Success -> inSession { publishing.source(postId) }.map { post.value to it }
            is Outcome.Failure -> post
        }
    when (outcome) {
        is Outcome.Success -> {
            val (post, source) = outcome.value
            mutableState.update { it.editingFrom(post = post, source = source) }
            prefillFields(mutableState.value)
            debug("edited post arrived (${post.media.size} files)")
        }

        is Outcome.Failure -> {
            debug("edited post failed: ${outcome.error::class.simpleName.orEmpty()}")
            mutableState.update { it.copy(isLoadingEdit = false, isEditFailed = true) }
            queue(ComposeEvent.ShowError(outcome.error))
        }
    }
}

/** What [call] answers in the account's session; without a session the account counts as signed out. */
private suspend fun <T> ComposeViewModel.inSession(call: suspend AccountSession.() -> Outcome<T>): Outcome<T> =
    sessionLookup.await()?.call() ?: Outcome.Failure(SessionError.Unauthorized)

/**
 * Puts [draft] as the new version of the post [editing]. A success hands the server's copy to every list and
 * closes the composer; a failure keeps the draft and offers a retry.
 */
internal suspend fun ComposeViewModel.saveEdit(
    draft: ComposeUiState,
    editing: Post,
) {
    when (val outcome = inSession { publishing.edit(postId = editing.id, edit = draft.toPostEdit()) }) {
        is Outcome.Success -> {
            mutableState.update { it.copy(isSending = false) }
            key?.let { posts.replace(account = it, post = outcome.value) }
            debug("edit saved")
            queue(ComposeEvent.Edited(outcome.value))
        }

        is Outcome.Failure -> {
            debug("edit failed: ${outcome.error::class.simpleName.orEmpty()}")
            failSend(outcome.error)
        }
    }
}
