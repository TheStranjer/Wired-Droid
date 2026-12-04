package zone.thewired.droid.feature.compose

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import zone.thewired.droid.core.logging.LogLevel
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.MediaAttachment
import zone.thewired.droid.core.protocol.session.AccountSession
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.protocol.session.isProcessed
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/** The name these checks write their log lines under. */
private const val LOG_TAG = "ServerMedia"

/** The waits before the first checks of a file the server processes; after them every wait is [PROCESSING_WAIT_CAP]. */
private val PROCESSING_WAITS = listOf(1.seconds, 2.seconds, 4.seconds)

/** The longest wait between two checks of a file the server processes. */
private val PROCESSING_WAIT_CAP = 8.seconds

/** How long the composer waits for the server to process a file before it calls the upload failed. */
private val PROCESSING_LIMIT = 10.minutes

/** The detail of the failure of a file the server did not process in time. */
private const val PROCESSING_TIMEOUT = "still processing"

/**
 * Asks the server about files it already has, waiting while it processes one or checking one of a restored
 * draft, and writes what it learns into [state]. The session comes from [session].
 */
internal class ServerMedia(
    private val state: MutableStateFlow<ComposeUiState>,
    private val session: suspend () -> AccountSession?,
    private val log: LogSink,
) {
    /**
     * Checks [mediaId] after each wait until the server has processed it, it fails, the reader removed
     * [localId], or [PROCESSING_LIMIT] has passed. The limit counts the waits, which virtual time controls.
     */
    suspend fun awaitProcessed(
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

    /** Asks the server about the restored file [mediaId] of [localId] and records what it says. */
    suspend fun verify(
        localId: String,
        mediaId: String,
    ) {
        val outcome = ask(mediaId)
        debug("restored file checked ($localId): ${outcome::class.simpleName.orEmpty()}")
        when {
            outcome is Outcome.Failure && outcome.error == SessionError.NotFound -> {
                expire(localId)
            }

            outcome is Outcome.Success && !outcome.value.isProcessed -> {
                settle(localId, awaitProcessed(localId = localId, mediaId = mediaId))
            }

            else -> {
                settle(localId, AttachmentStatus.Uploaded(mediaId))
            }
        }
    }

    /** Writes [status] into the attachment [localId], unless the reader removed it meanwhile. */
    fun settle(
        localId: String,
        status: AttachmentStatus,
    ) {
        state.update { draft -> draft.withAttachment(localId) { it.copy(status = status) } }
    }

    /** Drops the attachment [localId], whose file the server no longer has, and counts it. */
    private fun expire(localId: String) {
        debug("restored file expired ($localId)")
        state.update { it.withoutAttachment(localId).copy(expiredMediaCount = it.expiredMediaCount + 1) }
    }

    /** What one check of [mediaId] tells: uploaded, failed, or null to keep waiting (still processing or no answer). */
    private suspend fun check(mediaId: String): AttachmentStatus? {
        val outcome = ask(mediaId)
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

    /** The server's answer about [mediaId]; without a session the account counts as signed out. */
    private suspend fun ask(mediaId: String): Outcome<MediaAttachment> =
        session()?.run { publishing.media(mediaId) } ?: Outcome.Failure(SessionError.Unauthorized)

    /** Writes [message] to the log at the debug level. */
    private fun debug(message: String) {
        log.log(LogLevel.Debug, LOG_TAG, message)
    }
}
