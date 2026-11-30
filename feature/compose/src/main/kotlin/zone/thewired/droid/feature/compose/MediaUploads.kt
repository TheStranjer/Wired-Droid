package zone.thewired.droid.feature.compose

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import zone.thewired.droid.core.logging.LogLevel
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.protocol.session.AccountSession
import zone.thewired.droid.core.protocol.session.MediaUpload
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError

/** The name the uploads write their log lines under. */
private const val LOG_TAG = "MediaUploads"

/**
 * Reads the files the reader picks and sends them to the server, one coroutine on [scope] per file,
 * and writes how each one fares into [state]. The session comes from [session], the files from [reader].
 */
internal class MediaUploads(
    private val scope: CoroutineScope,
    private val state: MutableStateFlow<ComposeUiState>,
    private val reader: MediaReader,
    private val session: suspend () -> AccountSession?,
    private val log: LogSink,
) {
    /** How many attachments were made, so each gets its own local id. */
    private var made = 0

    /** Attaches the files at [uris] that still fit and uploads each; nothing is attached beside a poll. */
    fun add(uris: List<String>) {
        val fresh = uris.take(state.value.mediaSlots).map { newAttachment(it) }
        debug("add requested: ${uris.size} files, ${fresh.size} fit")
        if (fresh.isEmpty()) return
        state.update { it.withAttachments(fresh) }
        fresh.forEach { start(it.localId) }
    }

    /** Uploads the failed attachment [localId] again, with the description it has now. */
    fun retry(localId: String) {
        if (find(localId)?.status !is AttachmentStatus.Failed) return
        debug("retry requested ($localId)")
        state.update { draft -> draft.withAttachment(localId) { it.copy(status = AttachmentStatus.Uploading) } }
        start(localId)
    }

    /** A new attachment for [uri], waiting to be read. */
    private fun newAttachment(uri: String): AttachmentState {
        made++
        return AttachmentState(
            localId = "media-$made",
            uri = uri,
            mimeType = "",
            description = "",
            status = AttachmentStatus.Uploading,
        )
    }

    /** The attachment [localId] as the draft has it now, or null when the reader removed it. */
    private fun find(localId: String): AttachmentState? = state.value.attachments.firstOrNull { it.localId == localId }

    /** Starts reading and sending the attachment [localId]. */
    private fun start(localId: String) {
        scope.launch { upload(localId) }
    }

    /** Reads the attachment [localId], sends it and records what came of it, unless it was removed meanwhile. */
    private suspend fun upload(localId: String) {
        val uri = find(localId)?.uri ?: return
        val file = reader.read(uri)
        // The description is taken after the read, so what the reader typed meanwhile goes with the file.
        val current = find(localId) ?: return
        val status = if (file == null) AttachmentStatus.Failed(SessionError.NotFound) else send(current, file)
        debug("upload finished ($localId): ${status::class.simpleName.orEmpty()}")
        state.update { draft -> draft.withAttachment(localId) { it.copy(status = status) } }
    }

    /** Sends [file] with the description of [attachment]; the attachment learns the file's type on the way. */
    private suspend fun send(
        attachment: AttachmentState,
        file: MediaUpload,
    ): AttachmentStatus {
        state.update { draft -> draft.withAttachment(attachment.localId) { it.copy(mimeType = file.mimeType) } }
        val media =
            MediaUpload(
                fileName = file.fileName,
                mimeType = file.mimeType,
                description = attachment.description,
                bytes = file.bytes,
            )
        debug("upload started (${attachment.localId}, ${media.mimeType}, ${media.bytes.size} bytes)")
        val outcome = session()?.run { publishing.upload(media) } ?: Outcome.Failure(SessionError.Unauthorized)
        return when (outcome) {
            is Outcome.Success -> AttachmentStatus.Uploaded(outcome.value.id)
            is Outcome.Failure -> AttachmentStatus.Failed(outcome.error)
        }
    }

    /** Writes [message] to the log at the debug level. */
    private fun debug(message: String) {
        log.log(LogLevel.Debug, LOG_TAG, message)
    }
}
