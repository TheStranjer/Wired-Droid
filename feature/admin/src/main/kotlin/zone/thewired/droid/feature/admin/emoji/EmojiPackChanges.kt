package zone.thewired.droid.feature.admin.emoji

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import zone.thewired.droid.core.logging.LogLevel
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.protocol.admin.AdminEmojiPacksApi
import zone.thewired.droid.core.protocol.session.AccountSession
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError

/** The name the emoji pack view model and its changes write their log lines under. */
private const val LOG_TAG = "EmojiPackViewModel"

/** Writes one step of the emoji pack's work to the log. */
internal fun LogSink.debug(message: String) {
    log(level = LogLevel.Debug, tag = LOG_TAG, message = message)
}

/** Asks the server things for the emoji pack view model, carrying out one change at a time. */
internal class EmojiPackChanges(
    /** Where a change runs. */
    private val scope: CoroutineScope,
    /** The state that says whether a change is on its way and how it went. */
    private val state: MutableStateFlow<EmojiPackUiState>,
    /** Bumped after a change, so the emoji are loaded again. */
    private val refreshes: MutableStateFlow<Int>,
    /** The session of the account, or null when it is gone. */
    private val sessionLookup: Deferred<AccountSession?>,
    /** Where each step is written, for failure reports. */
    private val log: LogSink,
) {
    /** Runs [request] on the server's emoji packs; [what] names it in the log; [onDone] runs after it succeeded. */
    fun change(
        what: String,
        onDone: () -> Unit,
        request: suspend AdminEmojiPacksApi.() -> Outcome<Unit>,
    ) {
        if (state.value.isBusy) return
        log.debug("$what requested")
        state.update { it.copy(isBusy = true) }
        scope.launch {
            when (val outcome = call(request)) {
                is Outcome.Success -> {
                    log.debug("$what done")
                    state.update { it.copy(isBusy = false, error = null) }
                    refreshes.update { it + 1 }
                    onDone()
                }

                is Outcome.Failure -> {
                    log.debug("$what failed: ${outcome.error}")
                    state.update { it.copy(isBusy = false, error = outcome.error) }
                }
            }
        }
    }

    /** What [request] answers on the server's emoji packs; without a session the account counts as signed out. */
    suspend fun <T> call(request: suspend AdminEmojiPacksApi.() -> Outcome<T>): Outcome<T> =
        sessionLookup.await()?.run { admin.emojiPacks.request() } ?: Outcome.Failure(SessionError.Unauthorized)
}
