package zone.thewired.droid.feature.compose

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import zone.thewired.droid.core.datastore.StoredDraftMedia
import zone.thewired.droid.core.logging.LogLevel
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.MediaAttachment
import zone.thewired.droid.core.protocol.session.AccountSession
import zone.thewired.droid.core.protocol.session.MediaUpload
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.protocol.session.isProcessed

/** The name the uploads write their log lines under. */
private const val LOG_TAG = "MediaUploads"

/**
 * Reads the files the reader picks and sends them to the server, one coroutine on [scope] per file,
 * and writes how each one fares into [state], waiting for the server where it processes a file after the
 * upload. The files of a restored draft come back here too. Descriptions changed after their upload are sent
 * on request. The session comes from [session], the files from [reader].
 */
internal class MediaUploads(
    private val scope: CoroutineScope,
    private val state: MutableStateFlow<ComposeUiState>,
    private val reader: MediaReader,
    private val session: suspend () -> AccountSession?,
    private val log: LogSink,
) {
    /** What the server says about the files it has. */
    private val server = ServerMedia(state = state, session = session, log = log)

    /** How many attachments were made, so each gets its own local id. */
    private var made = 0

    /** Attaches the files at [uris] that still fit and uploads each; nothing is attached beside a poll. */
    fun add(uris: List<String>) {
        val fresh = uris.take(state.value.mediaSlots).map { newAttachment(it) }
        debug("add requested: ${uris.size} files, ${fresh.size} fit")
        if (fresh.isEmpty()) return
        state.update { it.withAttachments(fresh) }
        fresh.forEach { attachment -> scope.launch { upload(attachment.localId) } }
    }

    /**
     * Brings back the files of a restored draft: one the server has is checked, one it never got is uploaded
     * again from the device.
     */
    fun restore(media: List<StoredDraftMedia>) {
        val restored = media.map { it to newAttachment(it.uri) }.map { (stored, fresh) -> stored.restoredInto(fresh) }
        debug("restore requested: ${restored.size} files")
        if (restored.isEmpty()) return
        state.update { it.withAttachments(restored) }
        restored.forEach { attachment ->
            val mediaId = attachment.mediaId
            scope.launch {
                if (mediaId == null) {
                    upload(attachment.localId)
                } else {
                    server.verify(localId = attachment.localId, mediaId = mediaId)
                }
            }
        }
    }

    /** Uploads the failed attachment [localId] again, with the description it has now. */
    fun retry(localId: String) {
        if (state.value.findAttachment(localId)?.status !is AttachmentStatus.Failed) return
        debug("retry requested ($localId)")
        server.settle(localId, AttachmentStatus.Uploading)
        scope.launch { upload(localId) }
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

    /** Reads the attachment [localId], sends it and records what came of it, unless it was removed meanwhile. */
    private suspend fun upload(localId: String) {
        val uri = state.value.findAttachment(localId)?.uri ?: return
        val file = reader.read(uri)
        // The description is taken after the read, so what the reader typed meanwhile goes with the file.
        val current = state.value.findAttachment(localId) ?: return
        val status = if (file == null) AttachmentStatus.Failed(SessionError.NotFound) else send(current, file)
        debug("upload finished ($localId): ${status::class.simpleName.orEmpty()}")
        server.settle(localId, status)
    }

    /**
     * Sends [file] with the description of [attachment]; the attachment learns the file's type on the way,
     * and which description went with it.
     */
    private suspend fun send(
        attachment: AttachmentState,
        file: MediaUpload,
    ): AttachmentStatus {
        state.update { draft ->
            draft.withAttachment(attachment.localId) {
                it.copy(mimeType = file.mimeType, sentDescription = attachment.description)
            }
        }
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
            is Outcome.Success -> processed(attachment.localId, outcome.value)
            is Outcome.Failure -> AttachmentStatus.Failed(outcome.error)
        }
    }

    /** The status of the uploaded [media] of [localId]: uploaded at once, or after the server processed it. */
    private suspend fun processed(
        localId: String,
        media: MediaAttachment,
    ): AttachmentStatus {
        if (media.isProcessed) return AttachmentStatus.Uploaded(media.id)
        debug("upload processing ($localId)")
        server.settle(localId, AttachmentStatus.Processing(media.id))
        return server.awaitProcessed(localId = localId, mediaId = media.id)
    }

    /**
     * Sends every description the reader changed after its file reached the server, in order, and stops at
     * the first failure, which it returns; null when the server has them all.
     */
    suspend fun sendDescriptions(): SessionError? =
        state.value.attachments.firstNotNullOfOrNull { attachment ->
            val mediaId = attachment.mediaId
            if (mediaId == null || !attachment.isDescriptionChanged) null else describe(attachment, mediaId)
        }

    /** Sends the description of [attachment], whose file the server has as [mediaId]; null when it worked. */
    private suspend fun describe(
        attachment: AttachmentState,
        mediaId: String,
    ): SessionError? {
        val outcome =
            session()?.run { publishing.describeMedia(mediaId = mediaId, description = attachment.description) }
                ?: Outcome.Failure(SessionError.Unauthorized)
        debug("description sent ($mediaId): ${outcome::class.simpleName.orEmpty()}")
        return when (outcome) {
            is Outcome.Success -> {
                state.update { draft ->
                    draft.withAttachment(attachment.localId) { it.copy(sentDescription = attachment.description) }
                }
                null
            }

            is Outcome.Failure -> {
                outcome.error
            }
        }
    }

    /** Writes [message] to the log at the debug level. */
    private fun debug(message: String) {
        log.log(LogLevel.Debug, LOG_TAG, message)
    }
}

/** [fresh] carrying what this stored file knew: a file the server has starts as processing until it is checked. */
internal fun StoredDraftMedia.restoredInto(fresh: AttachmentState): AttachmentState =
    fresh.copy(
        mimeType = mimeType,
        description = description,
        sentDescription = sentDescription,
        status = mediaId?.let { AttachmentStatus.Processing(it) } ?: AttachmentStatus.Uploading,
    )
