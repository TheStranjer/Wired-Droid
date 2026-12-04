package zone.thewired.droid.feature.autoscrobble

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import zone.thewired.droid.core.data.AccountRepository
import zone.thewired.droid.core.datastore.AutoScrobbleOptIn
import zone.thewired.droid.core.datastore.AutoScrobbleRepository
import zone.thewired.droid.core.logging.LogLevel
import zone.thewired.droid.core.logging.LogSink
import javax.inject.Inject

/** The name this class writes its log lines under. */
private const val LOG_TAG = "AutoScrobbleOffer"

/** How long the state stays hot after the last collector leaves, so a rotation does not reload it. */
private const val STOP_TIMEOUT_MILLIS = 5_000L

/** Asks the reader whether to auto-scrobble, and for which accounts, while they haven't decided. */
@HiltViewModel
public class AutoScrobbleOfferViewModel
    @Inject
    constructor(
        /** The stored settings. */
        private val repository: AutoScrobbleRepository,
        /** The signed-in accounts. */
        private val accounts: AccountRepository,
        /** Receives the breadcrumbs. */
        private val log: LogSink,
    ) : ViewModel() {
        /** Whether the offer is asking which accounts. */
        private val step = MutableStateFlow(false)

        /** The storage keys of the accounts the reader ticked. */
        private val chosen = MutableStateFlow(emptySet<String>())

        /** Whether the reader backed out of the question, which hides the offer for this view model's life. */
        private val putOff = MutableStateFlow(false)

        /** Where [openSettings] queues its event until the screen collects it. */
        private val settingsChannel = Channel<Unit>(Channel.BUFFERED)

        /** What the dialog shows; hidden until the first read. */
        public val state: StateFlow<AutoScrobbleOfferUiState> =
            combine(
                flow = repository.settings,
                flow2 = accounts.accounts,
                flow3 = step,
                flow4 = chosen,
                flow5 = putOff,
                transform = { settings, signedIn, isChoosing, ticked, isOfferPutOff ->
                    AutoScrobbleOfferUiState(
                        isShown =
                            settings.optIn == AutoScrobbleOptIn.Undecided &&
                                signedIn.isNotEmpty() &&
                                !isOfferPutOff,
                        isChoosingAccounts = isChoosing,
                        accounts =
                            signedIn.map { account ->
                                val key = account.key.storageKey
                                AccountChoice(key = key, handle = account.handle.toString(), isChosen = key in ticked)
                            },
                    )
                },
            ).stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(stopTimeoutMillis = STOP_TIMEOUT_MILLIS),
                initialValue = AutoScrobbleOfferUiState(),
            )

        /** Asks the screen to open the auto-scrobble settings, where notification access is granted. */
        public val openSettings: Flow<Unit> = settingsChannel.receiveAsFlow()

        /** The reader said yes: turns it on for the only account, or asks which of several. */
        public fun accept() {
            viewModelScope.launch {
                val signedIn = accounts.accounts.first().map { it.key.storageKey }
                if (signedIn.size == 1) {
                    debug("accepted, accounts=1")
                    turnOn(signedIn)
                } else {
                    debug("choosing among ${signedIn.size}")
                    step.value = true
                }
            }
        }

        /** Ticks or unticks [account] (a storage key). */
        public fun toggle(account: String) {
            chosen.update { if (account in it) it - account else it + account }
        }

        /** Turns it on for the ticked accounts; does nothing while none is ticked. */
        public fun confirmAccounts() {
            val ticked = chosen.value
            if (ticked.isEmpty()) return
            viewModelScope.launch { turnOn(ticked) }
        }

        /** Goes back from the account choice to the question. */
        public fun back() {
            step.value = false
        }

        /** The reader pressed back: from the account choice back to the question, from the question away for now. */
        public fun dismiss() {
            if (step.value) {
                back()
            } else {
                debug("put off")
                putOff.value = true
            }
        }

        /** The reader said no. */
        public fun decline() {
            debug("declined")
            viewModelScope.launch { repository.update { it.copy(optIn = AutoScrobbleOptIn.Off) } }
        }

        /** Opts in with [chosenAccounts] (storage keys), then asks for the settings. */
        private suspend fun turnOn(chosenAccounts: Collection<String>) {
            repository.update { it.enabledFor(chosenAccounts) }
            settingsChannel.send(Unit)
        }

        /** Writes one step to the log. */
        private fun debug(message: String) {
            log.log(level = LogLevel.Debug, tag = LOG_TAG, message = message)
        }
    }
