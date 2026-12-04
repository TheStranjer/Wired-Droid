package zone.thewired.droid.feature.signin

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.SavedStateHandle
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
import zone.thewired.droid.core.logging.LogLevel
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.ServerAddress
import javax.inject.Inject

/** The name this view model writes its log lines under. */
private const val LOG_TAG = "SignInViewModel"

/** The key under which the typed address survives the view model being recreated. */
private const val KEY_ADDRESS = "address"

/** The key under which the view model remembers that [SignInViewModel.signInAgainTo] already ran. */
private const val KEY_SIGN_IN_AGAIN = "sign_in_again"

/** Holds the address being typed on the sign-in screen and starts the sign-in once it is connected. */
@HiltViewModel
public class SignInViewModel
    @Inject
    constructor(
        private val starter: SignInStarter,
        /** Where the breadcrumbs of each step go. */
        private val log: LogSink,
        /** Keeps the typed address across a recreated view model, such as after process death. */
        private val savedState: SavedStateHandle,
    ) : ViewModel() {
        /** Where [connect] queues its event until the screen collects it. */
        private val eventChannel = Channel<SignInEvent>(Channel.BUFFERED)

        /** The mutable state behind [state]. */
        private val mutableState = MutableStateFlow(SignInUiState())

        /** What the screen shows. */
        public val state: StateFlow<SignInUiState> = mutableState.asStateFlow()

        /** The text of the field; the screen's text field edits it directly, so no keystroke is lost. */
        public val address: TextFieldState = TextFieldState(initialText = savedState[KEY_ADDRESS] ?: "")

        /** What the screen should do once, such as opening the browser; each event arrives once. */
        public val events: Flow<SignInEvent> = eventChannel.receiveAsFlow()

        /** The check of the last connect, so that typing can drop an answer nobody waits for anymore. */
        private var check: Job? = null

        /** The address [signInAgainTo] filled in, until the field reports that edit; it is not a person's edit. */
        private var filledIn: String? = null

        init {
            var previous = address.text.toString()
            viewModelScope.launch {
                // The first emission is the text the field has when collecting starts; only a change is an edit.
                snapshotFlow { address.text.toString() }.collect { text ->
                    if (text != previous) {
                        previous = text
                        onAddressEdited(text)
                    }
                }
            }
        }

        /** Checks the typed address and, when its server is supported, asks the screen to open the browser. */
        public fun connect() {
            if (mutableState.value.status == SignInStatus.Checking) return
            val server = ServerAddress.parse(address.text.toString())
            if (server == null) {
                setStatus(SignInStatus.InvalidAddress)
            } else {
                setStatus(SignInStatus.Checking)
                debug("connect requested (${server.origin})")
                check = viewModelScope.launch { finish(starter.begin(server)) }
            }
        }

        /**
         * Fills in [address] and connects at once, for signing in again to a server the app knows. Only the first
         * call of this view model counts, even after it is recreated.
         */
        public fun signInAgainTo(address: String) {
            if (savedState.get<Boolean>(KEY_SIGN_IN_AGAIN) == true) return
            savedState[KEY_SIGN_IN_AGAIN] = true
            debug("sign in again requested")
            filledIn = address
            this.address.setTextAndPlaceCursorAtEnd(address)
            connect()
        }

        /** Shows how starting the sign-in ended, or opens the browser when it went well. */
        private suspend fun finish(result: BeginResult) {
            when (result) {
                is BeginResult.OpenBrowser -> {
                    debug("browser opens")
                    eventChannel.send(SignInEvent.OpenBrowser(url = result.url))
                    setStatus(SignInStatus.WaitingForBrowser)
                }

                is BeginResult.Unsupported -> {
                    debug("server unsupported")
                    setStatus(SignInStatus.Unsupported(reasons = result.reasons))
                }

                is BeginResult.Failed -> {
                    debug("connect failed: ${result.error}")
                    setStatus(SignInStatus.Failed(error = result.error))
                }
            }
        }

        /** Keeps [text] for a recreated view model and clears whatever was said about the previous address. */
        private fun onAddressEdited(text: String) {
            if (text == filledIn) {
                filledIn = null
                savedState[KEY_ADDRESS] = text
                return
            }
            check?.cancel()
            savedState[KEY_ADDRESS] = text
            debug("address edited (${text.length} chars)")
            setStatus(SignInStatus.Idle)
        }

        /** Replaces the status. */
        private fun setStatus(status: SignInStatus) {
            mutableState.update { it.copy(status = status) }
        }

        /** Writes one step to the log. */
        private fun debug(message: String) {
            log.log(level = LogLevel.Debug, tag = LOG_TAG, message = message)
        }
    }
