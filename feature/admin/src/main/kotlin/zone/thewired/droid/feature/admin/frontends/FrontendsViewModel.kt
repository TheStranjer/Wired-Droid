package zone.thewired.droid.feature.admin.frontends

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
import zone.thewired.droid.core.protocol.admin.AdminFrontend
import zone.thewired.droid.core.protocol.admin.AdminFrontendsApi
import zone.thewired.droid.core.protocol.session.AccountSession
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError

/** The identifier of the assisted account argument. */
private const val ACCOUNT = "account"

/** The name this view model writes its log lines under. */
private const val LOG_TAG = "FrontendsViewModel"

/** Holds the web frontends of an account's server, installs them and picks the default one. */
@HiltViewModel(assistedFactory = FrontendsViewModel.Factory::class)
public class FrontendsViewModel
    @AssistedInject
    constructor(
        @Assisted(ACCOUNT) account: String,
        sessions: SessionProvider,
        /** Where the view model writes what it is doing, for failure reports. */
        private val log: LogSink,
    ) : ViewModel() {
        /** Builds a view model for the frontends of an account's server; Hilt implements it. */
        @AssistedFactory
        public interface Factory {
            /** The view model of the frontends of the server of the account whose key is [account]. */
            public fun create(
                @Assisted(ACCOUNT) account: String,
            ): FrontendsViewModel
        }

        /** The session of the account, or null when it is gone. */
        private val sessionLookup: Deferred<AccountSession?> =
            viewModelScope.async { sessions.sessionFor(account) }

        /** The state as it changes. */
        private val mutableState = MutableStateFlow(FrontendsUiState())

        /** The frontends and what is going on with them. */
        public val state: StateFlow<FrontendsUiState> = mutableState.asStateFlow()

        init {
            reload()
        }

        /** Loads the frontends again. */
        public fun reload() {
            debug("frontends load requested")
            mutableState.update { it.copy(isLoading = true) }
            viewModelScope.launch {
                when (val outcome = call { frontends() }) {
                    is Outcome.Success -> {
                        debug("frontends arrived: ${outcome.value.size}")
                        mutableState.update { it.copy(frontends = outcome.value, isLoading = false, error = null) }
                    }

                    is Outcome.Failure -> {
                        debug("frontends load failed: ${outcome.error}")
                        mutableState.update { it.copy(isLoading = false, error = outcome.error) }
                    }
                }
            }
        }

        /** Installs [frontend] at its default version, or reinstalls it. */
        public fun install(frontend: AdminFrontend) {
            run(
                what = "install ${frontend.name} ${frontend.ref ?: "default"}",
                request = { install(name = frontend.name, ref = frontend.ref) },
                onSuccess = { copy(frontends = it, notice = FrontendNotice.Installed(frontend.name)) },
            )
        }

        /** Makes [frontend] the one the server serves; one with no version to name is left alone. */
        public fun makeDefault(frontend: AdminFrontend) {
            val ref = frontend.installedRefs.firstOrNull() ?: frontend.ref ?: return
            run(
                what = "make default ${frontend.name} $ref",
                request = { makePrimary(name = frontend.name, ref = ref) },
                onSuccess = { copy(notice = FrontendNotice.MadeDefault(frontend.name)) },
            )
        }

        /** Forgets the notice and the last error. */
        public fun dismiss() {
            debug("notice and error dismissed")
            mutableState.update { it.copy(notice = null, error = null) }
        }

        /**
         * Runs the change [request] on the server unless one is already on its way; [what] names it in the log and
         * [onSuccess] folds the answer into the state.
         */
        private fun <T> run(
            what: String,
            request: suspend AdminFrontendsApi.() -> Outcome<T>,
            onSuccess: FrontendsUiState.(T) -> FrontendsUiState,
        ) {
            if (mutableState.value.isBusy) return
            debug("$what requested")
            mutableState.update { it.copy(isBusy = true, notice = null) }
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

        /** What [request] answers on the server's frontends; without a session the account counts as signed out. */
        private suspend fun <T> call(request: suspend AdminFrontendsApi.() -> Outcome<T>): Outcome<T> =
            sessionLookup.await()?.run { admin.frontends.request() } ?: Outcome.Failure(SessionError.Unauthorized)

        /** Writes one step to the log. */
        private fun debug(message: String) {
            log.log(level = LogLevel.Debug, tag = LOG_TAG, message = message)
        }
    }
