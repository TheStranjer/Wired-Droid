package zone.thewired.droid.feature.admin.config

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
import zone.thewired.droid.core.protocol.admin.AdminConfigApi
import zone.thewired.droid.core.protocol.admin.ConfigField
import zone.thewired.droid.core.protocol.admin.ConfigValue
import zone.thewired.droid.core.protocol.session.AccountSession
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError

/** The identifier of the assisted account argument. */
private const val ACCOUNT = "account"

/** The name this view model writes its log lines under. */
private const val LOG_TAG = "ConfigViewModel"

/** Holds the config of an account's server and the admin's edits to it. */
@HiltViewModel(assistedFactory = ConfigViewModel.Factory::class)
public class ConfigViewModel
    @AssistedInject
    constructor(
        @Assisted(ACCOUNT) account: String,
        sessions: SessionProvider,
        /** Where the view model writes what it is doing, for failure reports; never a config value. */
        private val log: LogSink,
    ) : ViewModel() {
        /** Builds a view model for the config of an account's server; Hilt implements it. */
        @AssistedFactory
        public interface Factory {
            /** The view model of the config on the server of the account whose key is [account]. */
            public fun create(
                @Assisted(ACCOUNT) account: String,
            ): ConfigViewModel
        }

        /** The session of the account, or null when it is gone. */
        private val sessionLookup: Deferred<AccountSession?> =
            viewModelScope.async { sessions.sessionFor(account) }

        /** The state as it changes. */
        private val mutableState = MutableStateFlow(ConfigUiState())

        /** The config and the edits to it. */
        public val state: StateFlow<ConfigUiState> = mutableState.asStateFlow()

        init {
            reload()
        }

        /** Loads the config again; drafts are kept. */
        public fun reload() {
            debug("config load requested")
            mutableState.update { it.copy(isLoading = true) }
            viewModelScope.launch {
                when (val outcome = call { config() }) {
                    is Outcome.Success -> {
                        val snapshot = outcome.value
                        val counts = "${snapshot.settings.size} fields, needs reboot ${snapshot.isRebootNeeded}"
                        debug("config arrived: $counts")
                        mutableState.update { it.copy(snapshot = snapshot, isLoading = false, error = null) }
                        if (mutableState.value.descriptions.isEmpty()) loadDescriptions()
                    }

                    is Outcome.Failure -> {
                        debug("config load failed: ${outcome.error}")
                        mutableState.update { it.copy(isLoading = false, error = outcome.error) }
                    }
                }
            }
        }

        /** Loads the server's help text; it is optional, so a failure only goes to the log. */
        private fun loadDescriptions() {
            debug("descriptions requested")
            viewModelScope.launch {
                when (val outcome = call { descriptions() }) {
                    is Outcome.Success -> {
                        debug("descriptions arrived: ${outcome.value.size}")
                        mutableState.update { it.copy(descriptions = outcome.value) }
                    }

                    is Outcome.Failure -> {
                        debug("descriptions failed: ${outcome.error}")
                    }
                }
            }
        }

        /** Sets [field]'s draft to [value]; a value equal to the server's drops the draft instead. */
        public fun edit(
            field: ConfigField,
            value: ConfigValue,
        ) {
            if (mutableState.value.isBusy) return
            debug("edit $field")
            mutableState.update { current ->
                val isServers =
                    value ==
                        current.snapshot
                            ?.settings
                            ?.get(field)
                            ?.value
                current.copy(drafts = if (isServers) current.drafts - field else current.drafts + (field to value))
            }
        }

        /** Forgets every draft. */
        public fun discard() {
            debug("drafts discarded")
            mutableState.update { it.copy(drafts = emptyMap()) }
        }

        /** Stores every draft on the server; the drafts go once it has them. */
        public fun apply() {
            val drafts = mutableState.value.drafts
            if (drafts.isEmpty()) return
            change(what = "apply ${drafts.size} fields", request = { save(drafts) }) { current, snapshot ->
                current.copy(snapshot = snapshot, drafts = emptyMap())
            }
        }

        /** Drops [field]'s stored value, so the server's default applies again, and its draft. */
        public fun reset(field: ConfigField) {
            change(what = "reset $field", request = { reset(setOf(field)) }) { current, snapshot ->
                current.copy(snapshot = snapshot, drafts = current.drafts - field)
            }
        }

        /** Restarts the server so waiting changes take effect. */
        public fun restart() {
            change(what = "restart", request = { restart() }) { current, _ ->
                current.copy(snapshot = current.snapshot?.copy(isRebootNeeded = false))
            }
        }

        /** Forgets the last error. */
        public fun dismissError() {
            debug("error dismissed")
            mutableState.update { it.copy(error = null) }
        }

        /** Runs [request]; [what] names it in the log; [onDone] folds its answer into the state. Ignored while busy. */
        private fun <T> change(
            what: String,
            request: suspend AdminConfigApi.() -> Outcome<T>,
            onDone: (ConfigUiState, T) -> ConfigUiState,
        ) {
            if (mutableState.value.isBusy) return
            debug("$what requested")
            mutableState.update { it.copy(isBusy = true) }
            viewModelScope.launch {
                when (val outcome = call(request)) {
                    is Outcome.Success -> {
                        debug("$what done")
                        mutableState.update { onDone(it, outcome.value).copy(isBusy = false, error = null) }
                    }

                    is Outcome.Failure -> {
                        debug("$what failed: ${outcome.error}")
                        mutableState.update { it.copy(isBusy = false, error = outcome.error) }
                    }
                }
            }
        }

        /** What [request] answers on the server's config; without a session the account counts as signed out. */
        private suspend fun <T> call(request: suspend AdminConfigApi.() -> Outcome<T>): Outcome<T> =
            sessionLookup.await()?.run { admin.config.request() } ?: Outcome.Failure(SessionError.Unauthorized)

        /** Writes one step to the log. */
        private fun debug(message: String) {
            log.log(level = LogLevel.Debug, tag = LOG_TAG, message = message)
        }
    }
