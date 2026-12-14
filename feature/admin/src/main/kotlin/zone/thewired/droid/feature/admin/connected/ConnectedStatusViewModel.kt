package zone.thewired.droid.feature.admin.connected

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
import zone.thewired.droid.core.protocol.admin.ConnectedStatus
import zone.thewired.droid.core.protocol.session.AccountSession
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError

/** The identifier of the assisted account argument. */
private const val ACCOUNT = "account"

/** The name this view model writes its log lines under. */
private const val LOG_TAG = "ConnectedStatusViewModel"

/** Holds the report on how the Connected ranking of an account's server is doing. */
@HiltViewModel(assistedFactory = ConnectedStatusViewModel.Factory::class)
public class ConnectedStatusViewModel
    @AssistedInject
    constructor(
        @Assisted(ACCOUNT) account: String,
        sessions: SessionProvider,
        /** Where the view model writes what it is doing, for failure reports. */
        private val log: LogSink,
    ) : ViewModel() {
        /** Builds a view model for the Connected status of an account's server; Hilt implements it. */
        @AssistedFactory
        public interface Factory {
            /** The view model of the Connected status of the server of the account whose key is [account]. */
            public fun create(
                @Assisted(ACCOUNT) account: String,
            ): ConnectedStatusViewModel
        }

        /** The session of the account, or null when it is gone. */
        private val sessionLookup: Deferred<AccountSession?> =
            viewModelScope.async { sessions.sessionFor(account) }

        /** The state as it changes. */
        private val mutableState = MutableStateFlow(ConnectedStatusUiState())

        /** The report and what is going on with it. */
        public val state: StateFlow<ConnectedStatusUiState> = mutableState.asStateFlow()

        init {
            reload()
        }

        /** Loads the report again. */
        public fun reload() {
            debug("connected status requested")
            mutableState.update { it.copy(isLoading = true) }
            viewModelScope.launch {
                when (val outcome = status()) {
                    is Outcome.Success -> {
                        debug("connected status arrived: mode ${outcome.value.mode}")
                        mutableState.update { it.copy(status = outcome.value, isLoading = false, error = null) }
                    }

                    is Outcome.Failure -> {
                        debug("connected status failed: ${outcome.error}")
                        mutableState.update { it.copy(isLoading = false, error = outcome.error) }
                    }
                }
            }
        }

        /** The server's report; without a session the account counts as signed out. */
        private suspend fun status(): Outcome<ConnectedStatus> =
            sessionLookup.await()?.run { admin.connected.status() }
                ?: Outcome.Failure(SessionError.Unauthorized)

        /** Writes one step to the log. */
        private fun debug(message: String) {
            log.log(level = LogLevel.Debug, tag = LOG_TAG, message = message)
        }
    }
