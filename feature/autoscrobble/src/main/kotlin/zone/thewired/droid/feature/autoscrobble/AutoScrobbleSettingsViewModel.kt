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
import zone.thewired.droid.core.datastore.AutoScrobbleOptIn
import zone.thewired.droid.core.datastore.AutoScrobbleRepository
import zone.thewired.droid.core.datastore.AutoScrobbleSettings
import zone.thewired.droid.core.logging.LogLevel
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.Visibility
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
    ) : ViewModel() {
        /** Whether notification access was on when last asked. */
        private val accessFlow = MutableStateFlow(access.isGranted())

        /** What the screen shows; the defaults until the first read. */
        public val state: StateFlow<AutoScrobbleSettingsUiState> =
            combine(repository.settings, accessFlow) { settings, hasAccess ->
                uiState(settings = settings, hasAccess = hasAccess)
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
