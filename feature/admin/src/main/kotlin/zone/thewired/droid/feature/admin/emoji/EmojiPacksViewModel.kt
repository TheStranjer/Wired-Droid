package zone.thewired.droid.feature.admin.emoji

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.data.paging.sessionPager
import zone.thewired.droid.core.data.sessionFor
import zone.thewired.droid.core.logging.LogLevel
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.protocol.admin.AdminEmojiPack
import zone.thewired.droid.core.protocol.admin.AdminEmojiPacksApi
import zone.thewired.droid.core.protocol.session.AccountSession
import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.protocol.session.SessionError

/** The identifier of the assisted account argument. */
private const val ACCOUNT = "account"

/** The name this view model writes its log lines under. */
private const val LOG_TAG = "EmojiPacksViewModel"

/**
 * Holds the emoji packs of an account's server, a page at a time, and creates packs; built with the account's
 * `storageKey`.
 */
@HiltViewModel(assistedFactory = EmojiPacksViewModel.Factory::class)
public class EmojiPacksViewModel
    @AssistedInject
    constructor(
        @Assisted(ACCOUNT) account: String,
        sessions: SessionProvider,
        /** Where the view model writes what it is doing, for failure reports. */
        private val log: LogSink,
    ) : ViewModel() {
        /** Builds a view model for the emoji packs of an account's server; Hilt implements it. */
        @AssistedFactory
        public interface Factory {
            /** The view model of the emoji packs of the server of the account whose key is [account]. */
            public fun create(
                @Assisted(ACCOUNT) account: String,
            ): EmojiPacksViewModel
        }

        /** The session of the account, or null when it is gone. */
        private val sessionLookup: Deferred<AccountSession?> =
            viewModelScope.async { sessions.sessionFor(account) }

        /** How many times the list has been asked to load again. */
        private val refreshes = MutableStateFlow(0)

        /** The state as it changes. */
        private val mutableState = MutableStateFlow(EmojiPacksUiState())

        /** The busy flag, the reload notice and the last error. */
        public val state: StateFlow<EmojiPacksUiState> = mutableState.asStateFlow()

        /** The name typed for a new pack. */
        public val newPackName: TextFieldState = TextFieldState()

        /** The server's packs, page by page, by name; loads again after a pack is created. */
        @OptIn(ExperimentalCoroutinesApi::class)
        public val packs: Flow<PagingData<AdminEmojiPack>> =
            refreshes
                .flatMapLatest { sessionPager { cursor -> load(cursor) }.flow }
                .cachedIn(viewModelScope)

        /** Creates a pack named as [newPackName] says; a blank name does nothing. Clears the name once created. */
        public fun createPack() {
            val name = newPackName.text.toString().trim()
            if (name.isEmpty()) return
            val onDone = {
                newPackName.clearText()
                refreshes.update { it + 1 }
            }
            change(what = "create pack", onDone = onDone) { create(name) }
        }

        /** Asks the server to read its emoji from disk again. */
        public fun reload() {
            val onDone = {
                mutableState.update { it.copy(isReloaded = true) }
                refreshes.update { it + 1 }
            }
            change(what = "reload emoji", onDone = onDone) { reload() }
        }

        /** Forgets the reload notice. */
        public fun dismissNotice() {
            debug("notice dismissed")
            mutableState.update { it.copy(isReloaded = false) }
        }

        /** Forgets the last error. */
        public fun dismissError() {
            debug("error dismissed")
            mutableState.update { it.copy(error = null) }
        }

        /** One page of packs from [cursor]; without a session the account counts as signed out. */
        private suspend fun load(cursor: Cursor?): Outcome<Page<AdminEmojiPack>> {
            debug("emoji packs page requested: ${cursor?.value ?: "start"}")
            val outcome =
                sessionLookup.await()?.run { admin.emojiPacks.packs(cursor) }
                    ?: Outcome.Failure(SessionError.Unauthorized)
            debug(describe(outcome))
            return outcome
        }

        /** The shape of a page's [outcome] for the log. */
        private fun describe(outcome: Outcome<Page<AdminEmojiPack>>): String =
            when (outcome) {
                is Outcome.Success -> {
                    val next = if (outcome.value.next == null) "absent" else "present"
                    "emoji packs page arrived: ${outcome.value.items.size}, next $next"
                }

                is Outcome.Failure -> {
                    "emoji packs page failed: ${outcome.error}"
                }
            }

        /** Runs [request] on the server's emoji packs; [what] names it in the log; [onDone] runs after it succeeded. */
        private fun change(
            what: String,
            onDone: () -> Unit,
            request: suspend AdminEmojiPacksApi.() -> Outcome<Unit>,
        ) {
            if (mutableState.value.isBusy) return
            debug("$what requested")
            mutableState.update { it.copy(isBusy = true, isReloaded = false) }
            viewModelScope.launch {
                when (val outcome = call(request)) {
                    is Outcome.Success -> {
                        debug("$what done")
                        mutableState.update { it.copy(isBusy = false, error = null) }
                        onDone()
                    }

                    is Outcome.Failure -> {
                        debug("$what failed: ${outcome.error}")
                        mutableState.update { it.copy(isBusy = false, error = outcome.error) }
                    }
                }
            }
        }

        /** What [request] answers on the server's emoji packs; without a session the account counts as signed out. */
        private suspend fun call(request: suspend AdminEmojiPacksApi.() -> Outcome<Unit>): Outcome<Unit> =
            sessionLookup.await()?.run { admin.emojiPacks.request() } ?: Outcome.Failure(SessionError.Unauthorized)

        /** Writes one step to the log. */
        private fun debug(message: String) {
            log.log(level = LogLevel.Debug, tag = LOG_TAG, message = message)
        }
    }
