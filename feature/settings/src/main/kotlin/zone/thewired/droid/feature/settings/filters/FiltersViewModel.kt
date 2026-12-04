package zone.thewired.droid.feature.settings.filters

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Deferred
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
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.has
import zone.thewired.droid.core.protocol.session.AccountSession
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError

/** The name this view model writes its log lines under. */
private const val LOG_TAG = "FiltersViewModel"

/** Holds the content filters of one account, built with its `storageKey`, and deletes them on request. */
@HiltViewModel(assistedFactory = FiltersViewModel.Factory::class)
public class FiltersViewModel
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
            /** The view model of the filters of the account whose key is [account]. */
            public fun create(account: String): FiltersViewModel
        }

        /** The session of the account, or null when it is gone. */
        private val sessionLookup: Deferred<AccountSession?> = viewModelScope.async { sessions.sessionFor(account) }

        /** The state the screen shows, as it changes. */
        private val mutableState = MutableStateFlow(FiltersUiState())

        /** The list as the screen shows it. */
        public val state: StateFlow<FiltersUiState> = mutableState.asStateFlow()

        init {
            refresh()
        }

        /** Loads the filters again, for example after the editor saved one. */
        public fun refresh() {
            debug("load requested")
            mutableState.update { it.copy(isLoading = true) }
            viewModelScope.launch { load() }
        }

        /**
         * Deletes the filter [filterId]; it leaves the list at once and comes back with the error if the server
         * refuses.
         */
        public fun delete(filterId: String) {
            val previous = mutableState.value.filters
            mutableState.update { current ->
                current.copy(filters = current.filters.filterNot { it.id == filterId })
            }
            debug("delete requested: $filterId")
            viewModelScope.launch {
                val api = sessionLookup.await()?.filters
                when (val outcome = api?.delete(filterId) ?: Outcome.Failure(SessionError.Unauthorized)) {
                    is Outcome.Success -> {
                        debug("deleted: $filterId")
                    }

                    is Outcome.Failure -> {
                        debug("delete failed: ${outcome.error}")
                        mutableState.update { it.copy(filters = previous, error = outcome.error) }
                    }
                }
            }
        }

        /** Clears the error once the screen showed it. */
        public fun dismissError() {
            mutableState.update { it.copy(error = null) }
        }

        /** Asks the server for the filters and puts the answer into the state. */
        private suspend fun load() {
            val session = sessionLookup.await()
            val hasFilterGroups = session?.run { capabilities.has(Capability.FilterGroups) } != false
            when (val outcome = session?.run { filters.filters() } ?: Outcome.Failure(SessionError.Unauthorized)) {
                is Outcome.Success -> {
                    debug("filters arrived: ${outcome.value.size}, groups $hasFilterGroups")
                    mutableState.update {
                        FiltersUiState(isLoading = false, filters = outcome.value, hasFilterGroups = hasFilterGroups)
                    }
                }

                is Outcome.Failure -> {
                    debug("load failed: ${outcome.error}")
                    mutableState.update { current ->
                        current.copy(isLoading = false, error = outcome.error, hasFilterGroups = hasFilterGroups)
                    }
                }
            }
        }

        /** Writes one step to the log. */
        private fun debug(message: String) {
            log.log(level = LogLevel.Debug, tag = LOG_TAG, message = message)
        }
    }
