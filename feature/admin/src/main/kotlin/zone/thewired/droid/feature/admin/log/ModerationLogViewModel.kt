package zone.thewired.droid.feature.admin.log

import androidx.compose.foundation.text.input.TextFieldState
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
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.data.paging.sessionPager
import zone.thewired.droid.core.data.sessionFor
import zone.thewired.droid.core.logging.LogLevel
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.protocol.admin.AdminLogEntry
import zone.thewired.droid.core.protocol.session.AccountSession
import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.protocol.session.SessionError

/** The identifier of the assisted account argument. */
private const val ACCOUNT = "account"

/** The name this view model writes its log lines under. */
private const val LOG_TAG = "ModerationLogViewModel"

/** Holds the moderation log of an account's server, a page at a time, narrowed by a search. */
@HiltViewModel(assistedFactory = ModerationLogViewModel.Factory::class)
public class ModerationLogViewModel
    @AssistedInject
    constructor(
        @Assisted(ACCOUNT) account: String,
        sessions: SessionProvider,
        /** Where the view model writes what it is doing, for failure reports. */
        private val log: LogSink,
    ) : ViewModel() {
        /** Builds a view model for the moderation log of an account's server; Hilt implements it. */
        @AssistedFactory
        public interface Factory {
            /** The view model of the moderation log of the server of the account whose key is [account]. */
            public fun create(
                @Assisted(ACCOUNT) account: String,
            ): ModerationLogViewModel
        }

        /** The session of the account, or null when it is gone. */
        private val sessionLookup: Deferred<AccountSession?> =
            viewModelScope.async { sessions.sessionFor(account) }

        /** The search as typed. */
        public val searchField: TextFieldState = TextFieldState()

        /** The search as it was last applied. */
        private val mutableSearch = MutableStateFlow<String?>(null)

        /** The search the log is narrowed by, or null for all of it. */
        public val search: StateFlow<String?> = mutableSearch.asStateFlow()

        /** The log entries matching [search], newest first, page by page. */
        @OptIn(ExperimentalCoroutinesApi::class)
        public val entries: Flow<PagingData<AdminLogEntry>> =
            mutableSearch
                .flatMapLatest { search -> sessionPager { cursor -> load(search = search, cursor = cursor) }.flow }
                .cachedIn(viewModelScope)

        /** Narrows the log by what [searchField] holds; blank shows all of it. */
        public fun applySearch() {
            val typed =
                searchField.text
                    .toString()
                    .trim()
                    .ifEmpty { null }
            // The text itself stays out of the log: it may name a user.
            debug("search applied: ${if (typed == null) "cleared" else "present"}")
            mutableSearch.value = typed
        }

        /** One page of entries matching [search] from [cursor]; without a session the account counts as signed out. */
        private suspend fun load(
            search: String?,
            cursor: Cursor?,
        ): Outcome<Page<AdminLogEntry>> {
            debug("log page requested: ${cursor?.value ?: "start"}")
            val outcome =
                sessionLookup.await()?.run { admin.moderationLog.entries(search = search, cursor = cursor) }
                    ?: Outcome.Failure(SessionError.Unauthorized)
            debug(describe(outcome))
            return outcome
        }

        /** The shape of a page's [outcome] for the log, without what is in it. */
        private fun describe(outcome: Outcome<Page<AdminLogEntry>>): String =
            when (outcome) {
                is Outcome.Success -> {
                    val next = if (outcome.value.next == null) "absent" else "present"
                    "log page arrived: ${outcome.value.items.size}, next $next"
                }

                is Outcome.Failure -> {
                    "log page failed: ${outcome.error}"
                }
            }

        /** Writes one step to the log. */
        private fun debug(message: String) {
            log.log(level = LogLevel.Debug, tag = LOG_TAG, message = message)
        }
    }
