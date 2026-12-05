package zone.thewired.droid.feature.autoscrobble

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import zone.thewired.droid.core.data.AccountRepository
import zone.thewired.droid.core.data.StoredAccount
import zone.thewired.droid.core.datastore.AutoScrobbleOptIn
import zone.thewired.droid.core.datastore.AutoScrobbleRepository
import zone.thewired.droid.core.datastore.AutoScrobbleSettings
import zone.thewired.droid.core.logging.LogLevel
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.Visibility
import zone.thewired.droid.core.nowplaying.PlayerCatalogue
import zone.thewired.droid.core.nowplaying.PlayerMode
import zone.thewired.droid.core.nowplaying.isIgnored
import javax.inject.Inject

/** The name this class writes its log lines under. */
private const val LOG_TAG = "AutoScrobbleSettings"

/** How long the state stays hot after the last collector leaves, so a rotation does not reload it. */
private const val STOP_TIMEOUT_MILLIS = 5_000L

/** Holds the auto-scrobble settings the settings screen edits, and where the media listener stands. */
@HiltViewModel
public class AutoScrobbleSettingsViewModel
    @Inject
    constructor(
        /** The stored settings. */
        private val repository: AutoScrobbleRepository,
        /** The signed-in accounts. */
        private val accounts: AccountRepository,
        /** Checks the media listener. */
        private val recovery: ListenerRecovery,
        /** Receives the breadcrumbs. */
        private val log: LogSink,
        /** Names the apps. */
        labels: PlayerLabels,
        /** Reads whether the app may stay alive. */
        private val checks: StayRunningChecks,
        /** Starts or stops the keep-listening service. */
        private val keeper: KeepListening,
    ) : ViewModel() {
        /** What the last check said about staying alive. */
        private val stayRunning = MutableStateFlow(StayRunning())

        /** What the screen shows; the defaults until the first read. */
        public val state: StateFlow<AutoScrobbleSettingsUiState> =
            combine(
                flow = repository.settings,
                flow2 = accounts.accounts,
                flow3 = recovery.status,
                flow4 = stayRunning,
            ) { settings, signedIn, listener, stay ->
                uiState(settings = settings, listener = listener).copy(
                    players = playerRows(settings = settings, labels = labels),
                    accounts = accountRows(settings = settings, signedIn = signedIn),
                    isBatteryExempt = stay.isBatteryExempt,
                    hasAutostartPage = stay.hasAutostartPage,
                )
            }.stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(stopTimeoutMillis = STOP_TIMEOUT_MILLIS),
                initialValue = AutoScrobbleSettingsUiState(),
            )

        /** Checks the media listener, asking the system to start it when down, and whether the app may stay alive. */
        public fun recheck() {
            val found = recovery.recheck()
            debug("re-check: $found")
            stayRunning.value =
                StayRunning(isBatteryExempt = checks.isBatteryExempt(), hasAutostartPage = checks.hasAutostartPage())
        }

        /**
         * Turns auto-scrobble on or off. Turned on with one account and no account list yet, that account gets the
         * default apps; with several, the reader picks the accounts.
         */
        public fun setEnabled(isEnabled: Boolean) {
            viewModelScope.launch {
                val signedIn = accounts.accounts.first().map { it.key.storageKey }
                debug("enabled=$isEnabled, accounts=${signedIn.size}")
                repository.update { current ->
                    when {
                        !isEnabled -> current.copy(optIn = AutoScrobbleOptIn.Off)
                        current.accountPlayers.isEmpty() && signedIn.size == 1 -> current.enabledFor(signedIn)
                        else -> current.copy(optIn = AutoScrobbleOptIn.On)
                    }
                }
                keeper.sync()
            }
        }

        /** Sets whether the reader picks the player each time two play at once. */
        public fun setPriorityBypassed(isBypassed: Boolean) {
            update { it.copy(isPriorityBypassed = isBypassed) }
        }

        /** Sets whether a foreground service keeps auto-scrobble alive, then starts or stops it. */
        public fun setKeptListening(isKept: Boolean) {
            viewModelScope.launch {
                repository.update { it.copy(isKeptListening = isKept) }
                keeper.sync()
            }
        }

        /** Sets who sees listens. */
        public fun setVisibility(visibility: Visibility) {
            update { it.copy(visibility = visibility) }
        }

        /** Sets the mode of the app [player]. */
        public fun setPlayerMode(
            player: String,
            mode: PlayerMode,
        ) {
            debug("mode $player=$mode")
            update { it.withPlayerMode(player = player, mode = mode) }
        }

        /** Sets whether [account] (a storage key) takes listens; turning it on opts in. */
        public fun setAccountOn(
            account: String,
            isOn: Boolean,
        ) {
            debug("account on=$isOn")
            update { it.withAccountOn(account = account, isOn = isOn) }
        }

        /** Sets whether [account] takes listens from the app [player]; nothing changes while the account is off. */
        public fun setAccountPlayer(
            account: String,
            player: String,
            isAllowed: Boolean,
        ) {
            debug("account player $player allowed=$isAllowed")
            update { it.withAccountPlayer(account = account, player = player, isAllowed = isAllowed) }
        }

        /** Sets whether the name of the app [player] goes with [account]'s listens. */
        public fun setAccountPlayerNamed(
            account: String,
            player: String,
            isNamed: Boolean,
        ) {
            debug("account player $player named=$isNamed")
            update { it.withAccountPlayerNamed(account = account, player = player, isNamed = isNamed) }
        }

        /** Applies [transform] to the stored settings. */
        private fun update(transform: (AutoScrobbleSettings) -> AutoScrobbleSettings) {
            viewModelScope.launch { repository.update(transform) }
        }

        /** Writes one step to the log. */
        private fun debug(message: String) {
            log.log(level = LogLevel.Debug, tag = LOG_TAG, message = message)
        }
    }

/** What the system last said about the app being kept alive. */
internal data class StayRunning(
    /** Whether battery optimization is off for the app. */
    val isBatteryExempt: Boolean = false,
    /** Whether the phone has MIUI's autostart page. */
    val hasAutostartPage: Boolean = false,
)

/** What the screen shows for [settings] when the media listener stands at [listener]. */
internal fun uiState(
    settings: AutoScrobbleSettings,
    listener: ListenerStatus?,
): AutoScrobbleSettingsUiState =
    AutoScrobbleSettingsUiState(
        isEnabled = settings.optIn == AutoScrobbleOptIn.On,
        listener = listener,
        isPriorityBypassed = settings.isPriorityBypassed,
        visibility = settings.visibility,
        isKeptListening = settings.isKeptListening,
    )

/** Every app seen playing, except ignored ones, named by [labels] and sorted by name. */
internal fun playerRows(
    settings: AutoScrobbleSettings,
    labels: PlayerLabels,
): List<PlayerRow> =
    settings.seenPlayers
        .asSequence()
        .filterNot { PlayerCatalogue.profile(it).isIgnored }
        .map { PlayerRow(packageName = it, label = labels.label(it), mode = settings.modeOf(it)) }
        .sortedBy { it.label.lowercase() }
        .toList()

/** One row for each of the [signedIn] accounts, in their order. */
internal fun accountRows(
    settings: AutoScrobbleSettings,
    signedIn: List<StoredAccount>,
): List<AccountRow> =
    signedIn.map { account ->
        val key = account.key.storageKey
        AccountRow(
            key = key,
            handle = account.handle.toString(),
            isOn = key in settings.accountPlayers,
            players = settings.accountPlayers[key].orEmpty(),
            namedPlayers = settings.accountNamedPlayers[key].orEmpty(),
        )
    }
