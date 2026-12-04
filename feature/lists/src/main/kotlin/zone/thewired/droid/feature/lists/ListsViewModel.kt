package zone.thewired.droid.feature.lists

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.data.sessionFor
import zone.thewired.droid.core.logging.LogLevel
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.protocol.session.AccountSession
import zone.thewired.droid.core.protocol.session.ListApi
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.protocol.session.TimelineList

/** The name this view model writes its log lines under. */
private const val LOG_TAG = "ListsViewModel"

/** Holds the lists of one account, built with its `storageKey`, and creates, renames and deletes them. */
@HiltViewModel(assistedFactory = ListsViewModel.Factory::class)
public class ListsViewModel
    @AssistedInject
    constructor(
        @Assisted account: String,
        sessions: SessionProvider,
        /** Where the view model writes what it is doing, for failure reports. */
        private val log: LogSink,
    ) : ViewModel() {
        /** Builds a view model for an account; Hilt implements it. */
        @AssistedFactory
        public interface Factory {
            /** The view model of the lists of the account whose key is [account]. */
            public fun create(account: String): ListsViewModel
        }

        /** The session of the account, or null when it is gone. */
        private val sessionLookup: Deferred<AccountSession?> =
            viewModelScope.async { sessions.sessionFor(account) }

        /** The state the screen shows, as it changes. */
        private val mutableState = MutableStateFlow(ListsUiState())

        /** The load on its way, which a newer one replaces. */
        private var loading: Job? = null

        /** How many creates, renames and deletes are waiting for the server. */
        private var pendingChanges = 0

        /** The title of a new list as it is typed. */
        public val newTitle: TextFieldState = TextFieldState()

        /** The lists as the screen shows them. */
        public val state: StateFlow<ListsUiState> = mutableState.asStateFlow()

        init {
            refresh()
        }

        /** Loads the lists again. */
        public fun refresh() {
            debug("load requested")
            loading?.cancel()
            mutableState.update { it.copy(isLoading = true) }
            loading =
                viewModelScope.launch {
                    when (val outcome = call { lists() }) {
                        is Outcome.Success -> {
                            debug("lists arrived: ${outcome.value.size}")
                            mutableState.update { it.copy(isLoading = false, lists = outcome.value) }
                        }

                        is Outcome.Failure -> {
                            debug("load failed: ${outcome.error}")
                            mutableState.update { it.copy(isLoading = false, error = outcome.error) }
                        }
                    }
                }
        }

        /** Creates a list with the typed title and clears the field; a blank title does nothing. */
        public fun create() {
            val title = newTitle.text.toString().trim()
            if (title.isEmpty()) return
            debug("create requested")
            change {
                when (val outcome = call { create(title) }) {
                    is Outcome.Success -> {
                        debug("created: ${outcome.value.id}")
                        mutableState.update { it.copy(lists = it.lists + outcome.value) }
                        newTitle.clearText()
                    }

                    is Outcome.Failure -> {
                        debug("create failed: ${outcome.error}")
                        showError(outcome.error)
                    }
                }
            }
        }

        /** Renames the list [listId] to [title]; a blank title does nothing. */
        public fun rename(
            listId: String,
            title: String,
        ) {
            val trimmed = title.trim()
            if (trimmed.isEmpty()) return
            debug("rename requested: $listId")
            change {
                when (val outcome = call { rename(listId = listId, title = trimmed) }) {
                    is Outcome.Success -> {
                        debug("renamed: $listId")
                        replace(outcome.value)
                    }

                    is Outcome.Failure -> {
                        debug("rename failed: ${outcome.error}")
                        showError(outcome.error)
                    }
                }
            }
        }

        /** Deletes the list [listId]. */
        public fun delete(listId: String) {
            debug("delete requested: $listId")
            val index = mutableState.value.lists.indexOfFirst { it.id == listId }
            val removed = mutableState.value.lists.getOrNull(index)
            mutableState.update { shown -> shown.copy(lists = shown.lists.filterNot { it.id == listId }) }
            change {
                when (val outcome = call { delete(listId) }) {
                    is Outcome.Success -> {
                        debug("deleted: $listId")
                    }

                    is Outcome.Failure -> {
                        debug("delete failed: ${outcome.error}")
                        removed?.let { restore(list = it, index = index) }
                        showError(outcome.error)
                    }
                }
            }
        }

        /** Clears the error once the screen showed it. */
        public fun dismissError() {
            mutableState.update { it.copy(error = null) }
        }

        /** Runs [work], a change on the server, and shows that one is on its way until it ends. */
        private fun change(work: suspend () -> Unit) {
            pendingChanges++
            mutableState.update { it.copy(isWorking = true) }
            viewModelScope.launch {
                work()
                pendingChanges--
                mutableState.update { it.copy(isWorking = pendingChanges > 0) }
            }
        }

        /** What [request] answers on the account's lists; without a session the account counts as signed out. */
        private suspend fun <T> call(request: suspend ListApi.() -> Outcome<T>): Outcome<T> =
            sessionLookup.await()?.run { lists.request() } ?: Outcome.Failure(SessionError.Unauthorized)

        /** Shows [list] in place of the one with the same id. */
        private fun replace(list: TimelineList) {
            mutableState.update { shown ->
                shown.copy(lists = shown.lists.map { if (it.id == list.id) list else it })
            }
        }

        /** Puts [list] back at [index], unless a load brought it back already. */
        private fun restore(
            list: TimelineList,
            index: Int,
        ) {
            mutableState.update { shown ->
                if (shown.lists.any { it.id == list.id }) {
                    shown
                } else {
                    shown.copy(lists = shown.lists.take(index) + list + shown.lists.drop(index))
                }
            }
        }

        /** Shows why a call failed. */
        private fun showError(error: SessionError) {
            mutableState.update { it.copy(error = error) }
        }

        /** Writes one step to the log. */
        private fun debug(message: String) {
            log.log(level = LogLevel.Debug, tag = LOG_TAG, message = message)
        }
    }
