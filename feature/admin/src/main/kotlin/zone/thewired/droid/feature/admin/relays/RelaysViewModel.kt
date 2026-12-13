package zone.thewired.droid.feature.admin.relays

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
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
import zone.thewired.droid.core.protocol.admin.AdminRelay
import zone.thewired.droid.core.protocol.admin.AdminRelaysApi
import zone.thewired.droid.core.protocol.session.AccountSession
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError

/** The identifier of the assisted account argument. */
private const val ACCOUNT = "account"

/** The name this view model writes its log lines under. */
private const val LOG_TAG = "RelaysViewModel"

/** Holds the relays an account's server follows, follows new ones and unfollows them. */
@HiltViewModel(assistedFactory = RelaysViewModel.Factory::class)
public class RelaysViewModel
    @AssistedInject
    constructor(
        @Assisted(ACCOUNT) account: String,
        sessions: SessionProvider,
        /** Where the view model writes what it is doing, for failure reports. */
        private val log: LogSink,
    ) : ViewModel() {
        /** Builds a view model for the relays of an account's server; Hilt implements it. */
        @AssistedFactory
        public interface Factory {
            /** The view model of the relays of the server of the account whose key is [account]. */
            public fun create(
                @Assisted(ACCOUNT) account: String,
            ): RelaysViewModel
        }

        /** The session of the account, or null when it is gone. */
        private val sessionLookup: Deferred<AccountSession?> =
            viewModelScope.async { sessions.sessionFor(account) }

        /** The state as it changes. */
        private val mutableState = MutableStateFlow(RelaysUiState())

        /** The relays and what is going on with them. */
        public val state: StateFlow<RelaysUiState> = mutableState.asStateFlow()

        /** The address of the relay to follow next, as typed. */
        public val address: TextFieldState = TextFieldState()

        init {
            reload()
        }

        /** Loads the relays again. */
        public fun reload() {
            debug("relays load requested")
            mutableState.update { it.copy(isLoading = true) }
            viewModelScope.launch {
                when (val outcome = call { relays() }) {
                    is Outcome.Success -> {
                        debug("relays arrived: ${outcome.value.size}")
                        mutableState.update { it.copy(relays = outcome.value, isLoading = false, error = null) }
                    }

                    is Outcome.Failure -> {
                        debug("relays load failed: ${outcome.error}")
                        mutableState.update { it.copy(isLoading = false, error = outcome.error) }
                    }
                }
            }
        }

        /** Follows the typed relay; a blank address is left alone. */
        public fun follow() {
            val typed = address.text.toString().trim()
            if (typed.isEmpty()) return
            run(
                what = "follow $typed",
                request = { follow(typed) },
                onSuccess = { followed ->
                    address.clearText()
                    copy(relays = relays.filterNot { it.actor == followed.actor } + followed)
                },
            )
        }

        /** Stops following [relay]; [isForced] drops it even when it cannot be told. */
        public fun unfollow(
            relay: AdminRelay,
            isForced: Boolean,
        ) {
            run(
                what = "unfollow ${relay.actor} forced=$isForced",
                request = { unfollow(actor = relay.actor, isForced = isForced) },
                onSuccess = { copy(relays = relays - relay) },
            )
        }

        /** Forgets the last error. */
        public fun dismissError() {
            debug("error dismissed")
            mutableState.update { it.copy(error = null) }
        }

        /**
         * Runs the change [request] on the server unless one is already on its way; [what] names it in the log and
         * [onSuccess] folds the answer into the state.
         */
        private fun <T> run(
            what: String,
            request: suspend AdminRelaysApi.() -> Outcome<T>,
            onSuccess: RelaysUiState.(T) -> RelaysUiState,
        ) {
            if (mutableState.value.isBusy) return
            debug("$what requested")
            mutableState.update { it.copy(isBusy = true) }
            viewModelScope.launch {
                when (val outcome = call(request)) {
                    is Outcome.Success -> {
                        debug("$what done")
                        mutableState.update { it.onSuccess(outcome.value).copy(isBusy = false, error = null) }
                    }

                    is Outcome.Failure -> {
                        debug("$what failed: ${outcome.error}")
                        mutableState.update { it.copy(isBusy = false, error = outcome.error) }
                    }
                }
            }
        }

        /** What [request] answers on the server's relays; without a session the account counts as signed out. */
        private suspend fun <T> call(request: suspend AdminRelaysApi.() -> Outcome<T>): Outcome<T> =
            sessionLookup.await()?.run { admin.relays.request() } ?: Outcome.Failure(SessionError.Unauthorized)

        /** Writes one step to the log. */
        private fun debug(message: String) {
            log.log(level = LogLevel.Debug, tag = LOG_TAG, message = message)
        }
    }
