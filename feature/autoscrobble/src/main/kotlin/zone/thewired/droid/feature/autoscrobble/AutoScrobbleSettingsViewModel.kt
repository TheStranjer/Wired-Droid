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

/** Holds the auto-scrobble settings the settings screen edits, and whether notification access is on. */
@HiltViewModel
public class AutoScrobbleSettingsViewModel
    @Inject
    constructor(
        /** The stored settings. */
        private val repository: AutoScrobbleRepository,
        /** The signed-in accounts. */
        private val accounts: AccountRepository,
        /** Tells whether notification access is on. */
        private val access: ListenerAccess,
        /** Receives the breadcrumbs. */
        private val log: LogSink,
        /** Names the apps. */
        private val labels: PlayerLabels,
    ) : ViewModel() {
        /** Whether notification access was on when last asked. */
        private val accessFlow = MutableStateFlow(access.isGranted())

        /** What the screen shows; the defaults until the first read. */
        public val state: StateFlow<AutoScrobbleSettingsUiState> =
            combine(repository.settings, accounts.accounts, accessFlow) { settings, signedIn, hasAccess ->
                uiState(settings = settings, hasAccess = hasAccess).copy(
                    players = playerRows(settings),
                    accounts = accountRows(settings = settings, signedIn = signedIn),
                )
            }.stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(stopTimeoutMillis = STOP_TIMEOUT_MILLIS),
                initialValue = AutoScrobbleSettingsUiState(),
            )

        /** Asks again whether notification access is on: the reader may be back from system settings. */
        public fun refreshAccess() {
            val isGranted = access.isGranted()
            debug("access=$isGranted")
            accessFlow.value = isGranted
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
            }
        }

        /** Sets whether the reader picks the player each time two play at once. */
        public fun setPriorityBypassed(isBypassed: Boolean) {
            update { it.copy(isPriorityBypassed = isBypassed) }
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

        /** Every app seen playing, except ignored ones, named and sorted by name. */
        private fun playerRows(settings: AutoScrobbleSettings): List<PlayerRow> =
            settings.seenPlayers
                .asSequence()
                .filterNot { PlayerCatalogue.profile(it).isIgnored }
                .map { PlayerRow(packageName = it, label = labels.label(it), mode = settings.modeOf(it)) }
                .sortedBy { it.label.lowercase() }
                .toList()

        /** Applies [transform] to the stored settings. */
        private fun update(transform: (AutoScrobbleSettings) -> AutoScrobbleSettings) {
            viewModelScope.launch { repository.update(transform) }
        }

        /** Writes one step to the log. */
        private fun debug(message: String) {
            log.log(level = LogLevel.Debug, tag = LOG_TAG, message = message)
        }
    }

/** What the screen shows for [settings] when notification access is on or not ([hasAccess]). */
internal fun uiState(
    settings: AutoScrobbleSettings,
    hasAccess: Boolean,
): AutoScrobbleSettingsUiState =
    AutoScrobbleSettingsUiState(
        isEnabled = settings.optIn == AutoScrobbleOptIn.On,
        hasAccess = hasAccess,
        isPriorityBypassed = settings.isPriorityBypassed,
        visibility = settings.visibility,
    )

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
        )
    }
