package zone.thewired.droid.feature.compose

import zone.thewired.droid.core.datastore.DraftStore
import zone.thewired.droid.core.datastore.StoredDraft
import zone.thewired.droid.core.logging.LogLevel
import zone.thewired.droid.core.logging.LogSink
import kotlin.time.Clock

/** The name the draft keeper writes its log lines under. */
private const val LOG_TAG = "DraftKeeper"

/**
 * Saves, restores and deletes the draft of [account] kept under [context] in [store]. Once the draft is
 * finished (sent or discarded) it saves nothing more, so a late autosave cannot bring it back.
 */
internal class DraftKeeper(
    private val store: DraftStore,
    private val account: String,
    private val context: String,
    private val clock: Clock,
    private val log: LogSink,
) {
    /** Whether the draft was sent or discarded. */
    var isFinished = false
        private set

    /** The kept draft, or null when there is none. */
    suspend fun restore(): StoredDraft? {
        val stored = store.draft(account = account, context = context)
        debug("draft lookup ($context): ${if (stored == null) "none" else "found"}")
        return stored
    }

    /** Keeps [draft] with [idempotencyKey], or deletes the kept one when [draft] has nothing beyond [prefilled]. */
    suspend fun keep(
        draft: ComposeUiState,
        prefilled: String,
        idempotencyKey: String,
    ) {
        if (isFinished) return
        if (draft.isWorthKeeping(prefilled)) {
            val kept =
                draft.toStoredDraft(context = context, idempotencyKey = idempotencyKey, savedAt = clock.now())
            store.save(account = account, draft = kept)
            debug("draft saved ($context)")
        } else {
            store.delete(account = account, context = context)
            debug("draft cleared ($context): nothing to keep")
        }
    }

    /** Deletes the kept draft for good, after a send or a discard. */
    suspend fun finish() {
        isFinished = true
        store.delete(account = account, context = context)
        debug("draft deleted ($context)")
    }

    /** Writes [message] to the log at the debug level. */
    private fun debug(message: String) {
        log.log(LogLevel.Debug, LOG_TAG, message)
    }
}
