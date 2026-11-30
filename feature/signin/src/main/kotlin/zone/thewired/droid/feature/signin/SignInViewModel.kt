package zone.thewired.droid.feature.signin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import zone.thewired.droid.core.data.signin.BeginResult
import zone.thewired.droid.core.model.ServerAddress
import javax.inject.Inject

/** Holds the address being typed on the sign-in screen and starts the sign-in once it is connected. */
@HiltViewModel
public class SignInViewModel
    @Inject
    constructor(
        private val starter: SignInStarter,
    ) : ViewModel() {
        /** Where [connect] queues its event until the screen collects it. */
        private val eventChannel = Channel<SignInEvent>(Channel.BUFFERED)

        /** The mutable state behind [state]. */
        private val mutableState = MutableStateFlow(SignInUiState())

        /** What the screen shows. */
        public val state: StateFlow<SignInUiState> = mutableState.asStateFlow()

        /** What the screen should do once, such as opening the browser; each event arrives once. */
        public val events: Flow<SignInEvent> = eventChannel.receiveAsFlow()

        /** The check of the last connect, so that typing can drop an answer nobody waits for anymore. */
        private var check: Job? = null

        /** Keeps [text] as the address and clears whatever was said about the previous one. */
        public fun onAddressChange(text: String) {
            check?.cancel()
            mutableState.update { SignInUiState(address = text, status = SignInStatus.Idle) }
        }

        /** Checks the typed address and, when its server is supported, asks the screen to open the browser. */
        public fun connect() {
            if (mutableState.value.status == SignInStatus.Checking) return
            val server = ServerAddress.parse(mutableState.value.address)
            if (server == null) {
                setStatus(SignInStatus.InvalidAddress)
            } else {
                setStatus(SignInStatus.Checking)
                check = viewModelScope.launch { finish(starter.begin(server)) }
            }
        }

        /** Shows how starting the sign-in ended, or opens the browser when it went well. */
        private suspend fun finish(result: BeginResult) {
            when (result) {
                is BeginResult.OpenBrowser -> {
                    eventChannel.send(SignInEvent.OpenBrowser(url = result.url))
                    setStatus(SignInStatus.Idle)
                }

                is BeginResult.Unsupported -> {
                    setStatus(SignInStatus.Unsupported(reasons = result.reasons))
                }

                is BeginResult.Failed -> {
                    setStatus(SignInStatus.Failed(error = result.error))
                }
            }
        }

        /** Replaces the status, keeping the address. */
        private fun setStatus(status: SignInStatus) {
            mutableState.update { it.copy(status = status) }
        }
    }
