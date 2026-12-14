package zone.thewired.droid.feature.settings.connected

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
import zone.thewired.droid.core.data.connected.ConnectedPreferencesRepository
import zone.thewired.droid.core.data.ranking.ModelSharing
import zone.thewired.droid.core.data.sessionFor
import zone.thewired.droid.core.logging.LogLevel
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.has
import zone.thewired.droid.core.protocol.session.AccountSession
import zone.thewired.droid.core.protocol.session.ConnectedWeights
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError
import kotlin.math.roundToInt

/** The name this view model writes its log lines under. */
private const val LOG_TAG = "ConnectedWeightsViewModel"

/** Values are kept to hundredths, so a slider's float noise never reaches the server. */
private const val HUNDREDTHS = 100.0

/** What a call made without a session gives. */
private val UNAUTHORIZED = Outcome.Failure(SessionError.Unauthorized)

/** Holds one account's Connected weights, built with its `storageKey`; saves each change the reader makes. */
@HiltViewModel(assistedFactory = ConnectedWeightsViewModel.Factory::class)
public class ConnectedWeightsViewModel
    @AssistedInject
    constructor(
        @Assisted account: String,
        sessions: SessionProvider,
        connected: ConnectedPreferencesRepository,
        sharing: ModelSharing,
        /** Where the view model writes what it is doing, for failure reports. */
        private val log: LogSink,
    ) : ViewModel() {
        /** Builds a view model for an account; Hilt implements it. */
        @AssistedFactory
        public interface Factory {
            /** The view model of the Connected weights of the account whose key is [account]. */
            public fun create(account: String): ConnectedWeightsViewModel
        }

        /** The session of the account, or null when it is gone. */
        private val sessionLookup: Deferred<AccountSession?> = viewModelScope.async { sessions.sessionFor(account) }

        /** The state the screen shows, as it changes. */
        private val mutableState = MutableStateFlow(ConnectedWeightsUiState())

        /** The weights as the screen shows them. */
        public val state: StateFlow<ConnectedWeightsUiState> = mutableState.asStateFlow()

        /** The weights the server last kept, to go back to when a save fails. */
        private var saved: ConnectedWeights? = null

        /** Reads and changes the account's Connected preferences, shown above the weights. */
        internal val preferencesEditor =
            ConnectedPreferencesEditor(
                account = AccountKey.parse(account),
                repository = connected,
                sharing = sharing,
                state = mutableState,
                scope = viewModelScope,
                debug = ::debug,
            )

        init {
            load()
            preferencesEditor.start()
        }

        /** Asks the server for the weights, on opening the screen and again after a failure. */
        public fun load() {
            mutableState.update { it.copy(isLoading = true, error = null) }
            viewModelScope.launch {
                debug("weights requested")
                loadFrom(sessionLookup.await())
            }
        }

        /** Shows [value] on the slider of [weight] without saving it. */
        public fun preview(
            weight: ConnectedWeight,
            value: Double,
        ) {
            val rounded = (value * HUNDREDTHS).roundToInt() / HUNDREDTHS
            mutableState.update { it.copy(weights = it.weights?.withWeight(weight = weight, value = rounded)) }
        }

        /** Saves the weights as they are shown; does nothing before they load. */
        public fun save() {
            val weights = state.value.weights ?: return
            viewModelScope.launch {
                debug("weights save requested")
                // Weights are only shown once a session was found, so the lookup has a session here.
                val outcome = sessionLookup.await()?.run { discovery.saveConnectedWeights(weights) } ?: UNAUTHORIZED
                applySave(outcome)
            }
        }

        /** Puts every weight back to the default and saves; does nothing before the weights load. */
        public fun reset() {
            if (state.value.weights == null) return
            mutableState.update { it.copy(weights = ConnectedWeights()) }
            save()
        }

        /** Clears the error once the screen showed it. */
        public fun dismissError() {
            mutableState.update { it.copy(error = null) }
        }

        /** Puts what [session] says about the weights into the state. */
        private suspend fun loadFrom(session: AccountSession?) {
            when {
                session == null -> {
                    debug("weights skipped: no session")
                    mutableState.update { it.copy(isLoading = false, error = UNAUTHORIZED.error) }
                }

                !session.capabilities.has(Capability.ConnectedTimeline) -> {
                    debug("weights skipped: no connected timeline")
                    mutableState.update { it.copy(isLoading = false, isSupported = false) }
                }

                else -> {
                    applyLoad(session.discovery.connectedWeights())
                }
            }
        }

        /** Puts the server's answer to a load into the state. */
        private fun applyLoad(outcome: Outcome<ConnectedWeights>) {
            when (outcome) {
                is Outcome.Success -> {
                    saved = outcome.value
                    mutableState.update { it.copy(isLoading = false, weights = outcome.value) }
                    debug("weights arrived")
                }

                is Outcome.Failure -> {
                    mutableState.update { it.copy(isLoading = false, error = outcome.error) }
                    debug("weights failed: ${outcome.error}")
                }
            }
        }

        /** Puts the server's answer to a save into the state, going back to the kept weights when it failed. */
        private fun applySave(outcome: Outcome<ConnectedWeights>) {
            when (outcome) {
                is Outcome.Success -> {
                    saved = outcome.value
                    mutableState.update { it.copy(weights = outcome.value, error = null) }
                    debug("weights saved")
                }

                is Outcome.Failure -> {
                    mutableState.update { it.copy(weights = saved, error = outcome.error) }
                    debug("weights save failed: ${outcome.error}")
                }
            }
        }

        /** Writes one step to the log. */
        private fun debug(message: String) {
            log.log(level = LogLevel.Debug, tag = LOG_TAG, message = message)
        }
    }
