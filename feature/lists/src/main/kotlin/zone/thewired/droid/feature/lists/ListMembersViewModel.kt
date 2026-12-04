package zone.thewired.droid.feature.lists

import androidx.compose.foundation.text.input.TextFieldState
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import androidx.paging.filter
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.data.paging.sessionPager
import zone.thewired.droid.core.data.sessionFor
import zone.thewired.droid.core.logging.LogLevel
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.Author
import zone.thewired.droid.core.protocol.session.AccountSession
import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.ListApi
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.protocol.session.SessionError

/** The identifier of the assisted account argument, which Dagger needs to tell two strings apart. */
private const val ACCOUNT = "account"

/** The identifier of the assisted list id argument. */
private const val LIST_ID = "listId"

/** The name this view model writes its log lines under. */
private const val LOG_TAG = "ListMembersViewModel"

/**
 * Holds the members of one list of an account: their pages, a search among the accounts the reader follows to add
 * more, and removals. It is built with the account's `storageKey` and the list's id.
 */
@HiltViewModel(assistedFactory = ListMembersViewModel.Factory::class)
public class ListMembersViewModel
    @AssistedInject
    constructor(
        @Assisted(ACCOUNT) account: String,
        @Assisted(LIST_ID) private val listId: String,
        sessions: SessionProvider,
        /** Where the view model writes what it is doing, for failure reports. */
        private val log: LogSink,
    ) : ViewModel() {
        /** Builds a view model for a list of an account; Hilt implements it. */
        @AssistedFactory
        public interface Factory {
            /** The view model of the members of the list [listId] of the account whose key is [account]. */
            public fun create(
                @Assisted(ACCOUNT) account: String,
                @Assisted(LIST_ID) listId: String,
            ): ListMembersViewModel
        }

        /** The session of the account, or null when it is gone. */
        private val sessionLookup: Deferred<AccountSession?> =
            viewModelScope.async { sessions.sessionFor(account) }

        /** The ids of the members removed while the screen is open. */
        private val removedIds = MutableStateFlow<Set<String>>(emptySet())

        /** The state the screen shows, as it changes. */
        private val mutableState = MutableStateFlow(ListMembersUiState())

        /** Where requests to load the members again wait until the screen collects them. */
        private val refreshChannel = Channel<Unit>(Channel.CONFLATED)

        /** The search on its way, which a newer one replaces. */
        private var searching: Job? = null

        /** The search among followed accounts as it is typed. */
        public val query: TextFieldState = TextFieldState()

        /** The members, page by page, without the ones removed while the screen is open. */
        public val members: Flow<PagingData<Author>> =
            combine(
                flow = sessionPager { cursor -> load(cursor) }.flow.cachedIn(viewModelScope),
                flow2 = removedIds,
            ) { data, removed -> data.filter { it.id !in removed } }

        /** The search results, pending calls and errors. */
        public val state: StateFlow<ListMembersUiState> = mutableState.asStateFlow()

        /** Each item asks the screen to load the members again, after one was added. */
        public val refreshRequests: Flow<Unit> = refreshChannel.receiveAsFlow()

        /** Searches the followed accounts for the typed query; a blank query clears the suggestions. */
        public fun search() {
            val text = query.text.toString().trim()
            searching?.cancel()
            if (text.isEmpty()) {
                mutableState.update { it.copy(suggestions = emptyList(), isSearching = false) }
                return
            }
            debug("search requested")
            mutableState.update { it.copy(isSearching = true) }
            searching =
                viewModelScope.launch {
                    when (val outcome = call { followedAccounts(text) }) {
                        is Outcome.Success -> {
                            debug("suggestions arrived: ${outcome.value.size}")
                            mutableState.update { it.copy(suggestions = outcome.value, isSearching = false) }
                        }

                        is Outcome.Failure -> {
                            debug("search failed: ${outcome.error}")
                            mutableState.update { it.copy(isSearching = false, error = outcome.error) }
                        }
                    }
                }
        }

        /** Adds [author] to the list; on success it leaves the suggestions and the members load again. */
        public fun add(author: Author) {
            val accountId = author.id
            debug("add requested: $accountId")
            markPending(accountId)
            viewModelScope.launch {
                when (val outcome = call { addMember(listId = listId, accountId = accountId) }) {
                    is Outcome.Success -> {
                        debug("added: $accountId")
                        mutableState.update { shown ->
                            shown.copy(suggestions = shown.suggestions.filterNot { it.id == accountId })
                        }
                        removedIds.update { it - accountId }
                        refreshChannel.trySend(Unit)
                    }

                    is Outcome.Failure -> {
                        debug("add failed: ${outcome.error}")
                        mutableState.update { it.copy(error = outcome.error) }
                    }
                }
                clearPending(accountId)
            }
        }

        /**
         * Removes the member [accountId]; it leaves the list at once and comes back with the error if the server
         * refuses.
         */
        public fun remove(accountId: String) {
            debug("remove requested: $accountId")
            removedIds.update { it + accountId }
            markPending(accountId)
            viewModelScope.launch {
                when (val outcome = call { removeMember(listId = listId, accountId = accountId) }) {
                    is Outcome.Success -> {
                        debug("removed: $accountId")
                    }

                    is Outcome.Failure -> {
                        debug("remove failed: ${outcome.error}")
                        removedIds.update { it - accountId }
                        mutableState.update { it.copy(error = outcome.error) }
                    }
                }
                clearPending(accountId)
            }
        }

        /** Clears the error once the screen showed it. */
        public fun dismissError() {
            mutableState.update { it.copy(error = null) }
        }

        /** One page of the members, starting at [cursor] or at the beginning when it is null. */
        private suspend fun load(cursor: Cursor?): Outcome<Page<Author>> {
            debug("members page requested: ${cursor?.value ?: "start"}")
            return call { members(listId = listId, cursor = cursor) }
        }

        /** What [request] answers on the account's lists; without a session the account counts as signed out. */
        private suspend fun <T> call(request: suspend ListApi.() -> Outcome<T>): Outcome<T> =
            sessionLookup.await()?.run { lists.request() } ?: Outcome.Failure(SessionError.Unauthorized)

        /** Notes that the account [accountId] is being added or removed. */
        private fun markPending(accountId: String) {
            mutableState.update { it.copy(pendingIds = it.pendingIds + accountId) }
        }

        /** Notes that the server answered about the account [accountId]. */
        private fun clearPending(accountId: String) {
            mutableState.update { it.copy(pendingIds = it.pendingIds - accountId) }
        }

        /** Writes one step to the log. */
        private fun debug(message: String) {
            log.log(level = LogLevel.Debug, tag = LOG_TAG, message = message)
        }
    }
