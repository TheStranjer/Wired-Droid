package zone.thewired.droid.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import zone.thewired.droid.core.data.AccountRepository
import zone.thewired.droid.core.datastore.AppSettings
import zone.thewired.droid.core.datastore.AppSettingsRepository
import zone.thewired.droid.core.datastore.ListenAgeUnit
import zone.thewired.droid.core.logging.LogBuffer
import zone.thewired.droid.core.push.PushStatus
import zone.thewired.droid.core.push.PushSwitch
import javax.inject.Inject

/** Holds the app settings the settings screen edits and builds the diagnostics text it shares. */
@HiltViewModel
public class SettingsViewModel
    @Inject
    constructor(
        private val repository: AppSettingsRepository,
        private val logBuffer: LogBuffer,
        private val accounts: AccountRepository,
        private val deviceInfo: DeviceInfo,
        private val push: PushSwitch,
    ) : ViewModel() {
        /** Where [shareLogs] queues its event until the screen collects it. */
        private val eventChannel = Channel<SettingsEvent>(Channel.BUFFERED)

        /** The settings as stored; the defaults until the first read. */
        public val settings: StateFlow<AppSettings> =
            repository.settings.stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(stopTimeoutMillis = STOP_TIMEOUT_MILLIS),
                initialValue = AppSettings(),
            )

        /** What the screen should do once, such as sharing the diagnostics; each event arrives once. */
        public val events: Flow<SettingsEvent> = eventChannel.receiveAsFlow()

        /** Where push stands, for the status line. */
        public val pushStatus: StateFlow<PushStatus> = push.status

        /** Applies the theme whose lowercase name is [id]. */
        public fun selectTheme(id: String) {
            update { it.copy(themeId = id) }
        }

        /** Shows or hides avatars. */
        public fun setAvatarsShown(isShown: Boolean) {
            update { it.copy(areAvatarsShown = isShown) }
        }

        /** Shows or hides media previews. */
        public fun setMediaShown(isShown: Boolean) {
            update { it.copy(isMediaShown = isShown) }
        }

        /** Shows or hides post authors' latest listens on their posts. */
        public fun setListensShown(isShown: Boolean) {
            update { it.copy(areListensShown = isShown) }
        }

        /** Hides listens older than [amount] [unit]s; the amount is kept between 1 and 99. */
        public fun setListenMaxAge(
            amount: Int,
            unit: ListenAgeUnit,
        ) {
            val kept = amount.coerceIn(minimumValue = MIN_LISTEN_MAX_AGE, maximumValue = MAX_LISTEN_MAX_AGE)
            update { it.copy(listenMaxAgeAmount = kept, listenMaxAgeUnit = unit) }
        }

        /** Turns push on or off. */
        public fun setPushEnabled(isEnabled: Boolean) {
            viewModelScope.launch { if (isEnabled) push.enable() else push.disable() }
        }

        /** Turns push on when the person granted the notification permission; a refusal leaves it off. */
        public fun onNotificationPermission(isGranted: Boolean) {
            if (isGranted) setPushEnabled(true)
        }

        /** Builds the diagnostics text and asks the screen to share it. */
        public fun shareLogs() {
            viewModelScope.launch { eventChannel.send(SettingsEvent.Share(text = diagnosticsText())) }
        }

        /**
         * The text a person shares with a bug report: a header naming the app, the device and each
         * account with its capabilities, then the app's recent log with its secrets removed.
         */
        public suspend fun diagnosticsText(): String =
            logBuffer.export(header = diagnosticsHeader(device = deviceInfo, accounts = accounts.accounts.first()))

        /** Applies [transform] to the stored settings. */
        private fun update(transform: (AppSettings) -> AppSettings) {
            viewModelScope.launch { repository.update(transform) }
        }

        private companion object {
            /** How long the settings stay hot after the last collector leaves, so a rotation does not reload them. */
            const val STOP_TIMEOUT_MILLIS = 5_000L
        }
    }
