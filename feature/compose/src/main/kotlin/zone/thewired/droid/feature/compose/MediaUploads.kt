package zone.thewired.droid.feature.compose

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import zone.thewired.droid.core.logging.LogLevel
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.MediaAttachment
import zone.thewired.droid.core.protocol.session.AccountSession
import zone.thewired.droid.core.protocol.session.MediaUpload
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.protocol.session.isProcessed
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/** The name the uploads write their log lines under. */
private const val LOG_TAG = "MediaUploads"

/** The waits before the first checks of a file the server processes; after them every wait is [PROCESSING_WAIT_CAP]. */
private val PROCESSING_WAITS = listOf(1.seconds, 2.seconds, 4.seconds)

/** The longest wait between two checks of a file the server processes. */
private val PROCESSING_WAIT_CAP = 8.seconds

/** How long the composer waits for the server to process a file before it calls the upload failed. */
private val PROCESSING_LIMIT = 10.minutes

/** The detail of the failure of a file the server did not process in time. */
private const val PROCESSING_TIMEOUT = "still processing"

/**
 * Reads the files the reader picks and sends them to the server, one coroutine on [scope] per file,
 * and writes how each one fares into [state], waiting for the server where it processes a file after the
 * upload. Descriptions changed after their upload are sent on request. The session comes from [session], the
 * files from [reader].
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
        fresh.forEach { attachment -> scope.launch { upload(attachment.localId) } }
    }

    /** Uploads the failed attachment [localId] again, with the description it has now. */
    fun retry(localId: String) {
        if (state.value.findAttachment(localId)?.status !is AttachmentStatus.Failed) return
        debug("retry requested ($localId)")
        state.update { draft -> draft.withAttachment(localId) { it.copy(status = AttachmentStatus.Uploading) } }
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
        state.update { draft -> draft.withAttachment(localId) { it.copy(status = status) } }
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
        state.update { draft ->
            draft.withAttachment(localId) { it.copy(status = AttachmentStatus.Processing(media.id)) }
        }
        return awaitProcessed(localId, media.id)
    }

    /**
     * Checks [mediaId] after each wait until the server has processed it, it fails, the reader removed
     * [localId], or [PROCESSING_LIMIT] has passed. The limit counts the waits, which virtual time controls.
     */
    private suspend fun awaitProcessed(
        localId: String,
        mediaId: String,
    ): AttachmentStatus {
        var waited = Duration.ZERO
        var attempt = 0
        var result: AttachmentStatus? = null
        while (result == null && waited < PROCESSING_LIMIT && state.value.findAttachment(localId) != null) {
            val wait = PROCESSING_WAITS.getOrElse(attempt) { PROCESSING_WAIT_CAP }
            delay(wait)
            waited += wait
            attempt++
            // The reader may have removed the file during the wait; then there is nothing to ask about.
            result = state.value.findAttachment(localId)?.let { check(mediaId) }
        }
        return result ?: AttachmentStatus.Failed(SessionError.Network(detail = PROCESSING_TIMEOUT))
    }

    /** What one check of [mediaId] tells: uploaded, failed, or null to keep waiting (still processing or no answer). */
    private suspend fun check(mediaId: String): AttachmentStatus? {
        val outcome = session()?.run { publishing.media(mediaId) } ?: Outcome.Failure(SessionError.Unauthorized)
        debug("processing check ($mediaId): ${outcome::class.simpleName.orEmpty()}")
        return when (outcome) {
            is Outcome.Success -> {
                if (outcome.value.isProcessed) AttachmentStatus.Uploaded(mediaId) else null
            }

            is Outcome.Failure -> {
                if (outcome.error is SessionError.Network) null else AttachmentStatus.Failed(outcome.error)
            }
        }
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
